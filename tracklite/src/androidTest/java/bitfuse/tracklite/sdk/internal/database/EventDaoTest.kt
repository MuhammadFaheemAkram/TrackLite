package bitfuse.tracklite.sdk.internal.database

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EventDaoTest {
    private lateinit var database: TrackLiteDatabase
    private lateinit var dao: EventDao

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TrackLiteDatabase::class.java,
        ).build()
        dao = database.eventDao()
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndQueryPendingEventsInOrder() = runTest {
        dao.insert(event(id = "later", timestamp = 2L))
        dao.insert(event(id = "earlier", timestamp = 1L))

        val pending = dao.getEventsByStatus(EventStatus.PENDING, limit = 20)

        assertEquals(listOf("earlier", "later"), pending.map(EventEntity::id))
    }

    @Test
    fun markSentRemovesEventFromPendingQueue() = runTest {
        dao.insert(event(id = "event-1"))

        assertEquals(1, dao.updateStatus(listOf("event-1"), EventStatus.SENT))

        assertEquals(EventStatus.SENT, dao.getEvent("event-1")?.status)
        assertEquals(
            emptyList<EventEntity>(),
            dao.getEventsByStatus(EventStatus.PENDING, limit = 20),
        )
    }

    @Test
    fun markFailedIncrementsRetryCount() = runTest {
        dao.insert(event(id = "event-1"))

        assertEquals(1, dao.markFailed(listOf("event-1")))

        val failed = dao.getEvent("event-1")
        assertEquals(EventStatus.FAILED, failed?.status)
        assertEquals(1, failed?.retryCount)
    }

    @Test
    fun retryFailedEventsReturnsThemToPending() = runTest {
        dao.insert(event(id = "event-1", status = EventStatus.FAILED, retryCount = 2))

        assertEquals(1, dao.retryFailedEvents(maxRetryCount = 4))

        assertEquals(EventStatus.PENDING, dao.getEvent("event-1")?.status)
        assertEquals(2, dao.getEvent("event-1")?.retryCount)
    }

    @Test
    fun retryLimitLeavesExhaustedEventsFailed() = runTest {
        dao.insert(event(id = "event-1", status = EventStatus.FAILED, retryCount = 4))

        assertEquals(0, dao.retryFailedEvents(maxRetryCount = 4))

        assertEquals(EventStatus.FAILED, dao.getEvent("event-1")?.status)
        assertEquals(0, dao.countRetryableFailedEvents(maxRetryCount = 4))
    }

    @Test
    fun recoverSendingEventsReturnsInterruptedWorkToPending() = runTest {
        dao.insert(event(id = "event-1", status = EventStatus.SENDING))

        assertEquals(1, dao.recoverSendingEvents())

        assertEquals(EventStatus.PENDING, dao.getEvent("event-1")?.status)
    }

    @Test
    fun queryingUnknownEventReturnsNull() = runTest {
        assertNull(dao.getEvent("missing"))
    }

    @Test
    fun eventFlowEmitsAfterInsert() = runTest {
        dao.observeEvents().test {
            assertEquals(emptyList<EventEntity>(), awaitItem())

            dao.insert(event(id = "event-1"))

            assertEquals("event-1", awaitItem().single().id)
            cancelAndIgnoreRemainingEvents()
        }
    }

    @Test
    fun statisticsFlowCountsEveryDeliveryState() = runTest {
        dao.insert(event(id = "pending", status = EventStatus.PENDING))
        dao.insert(event(id = "sending", status = EventStatus.SENDING))
        dao.insert(event(id = "sent", status = EventStatus.SENT))
        dao.insert(event(id = "failed", status = EventStatus.FAILED))

        val statistics = dao.observeStatistics().first()

        assertEquals(4L, statistics.totalCount)
        assertEquals(1L, statistics.pendingCount)
        assertEquals(1L, statistics.sendingCount)
        assertEquals(1L, statistics.sentCount)
        assertEquals(1L, statistics.failedCount)
    }

    private fun event(
        id: String,
        timestamp: Long = 1L,
        status: EventStatus = EventStatus.PENDING,
        retryCount: Int = 0,
    ) = EventEntity(
        id = id,
        eventName = "test_event",
        timestamp = timestamp,
        userId = null,
        payload = "{}",
        status = status,
        retryCount = retryCount,
    )
}
