package bitfuse.tracklite.sdk.internal.dispatcher

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import bitfuse.tracklite.sdk.internal.database.EventStatus
import bitfuse.tracklite.sdk.internal.database.TrackLiteDatabase
import bitfuse.tracklite.sdk.internal.mapper.EventMapper
import bitfuse.tracklite.sdk.internal.network.FakeAnalyticsApi
import bitfuse.tracklite.sdk.internal.queue.RoomEventQueue
import bitfuse.tracklite.sdk.internal.repository.DefaultEventRepository
import bitfuse.tracklite.sdk.model.TrackLiteEvent
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class EventUploadManagerIntegrationTest {
    private lateinit var database: TrackLiteDatabase
    private lateinit var repository: DefaultEventRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            TrackLiteDatabase::class.java,
        ).build()
        repository = DefaultEventRepository(
            eventQueue = RoomEventQueue(database.eventDao()),
            eventMapper = EventMapper(),
        )
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun successfulUploadPersistsSentStatus() = runTest {
        repository.saveEvent(event("event-1"))
        val manager = manager(failureRate = 0.0)

        val result = manager.uploadPendingEvents()

        assertEquals(1, result.sentCount)
        assertEquals(EventStatus.SENT, database.eventDao().getEvent("event-1")?.status)
        assertEquals(0, database.eventDao().getEvent("event-1")?.retryCount)
    }

    @Test
    fun failedUploadPersistsFailedStatusAndRetryCount() = runTest {
        repository.saveEvent(event("event-1"))
        val manager = manager(failureRate = 1.0)

        val result = manager.uploadPendingEvents()

        assertEquals(1, result.failedCount)
        assertEquals(EventStatus.FAILED, database.eventDao().getEvent("event-1")?.status)
        assertEquals(1, database.eventDao().getEvent("event-1")?.retryCount)
    }

    private fun manager(failureRate: Double) = EventUploadManager(
        repository = repository,
        analyticsApi = FakeAnalyticsApi(
            failureRate = failureRate,
            networkDelayMillis = 0L,
        ),
        batchSize = 20,
    )

    private fun event(id: String) = TrackLiteEvent(
        id = id,
        eventName = "integration_test",
        timestamp = 1L,
        userId = "user-1",
        properties = mapOf("source" to "instrumentation"),
    )
}
