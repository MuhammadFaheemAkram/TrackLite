package dev.tracklite.sdk.internal.dispatcher

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import dev.tracklite.sdk.internal.TrackLiteManager
import dev.tracklite.sdk.internal.database.EventStatus
import dev.tracklite.sdk.internal.database.TrackLiteDatabase
import dev.tracklite.sdk.internal.mapper.EventMapper
import dev.tracklite.sdk.internal.network.FakeAnalyticsApi
import dev.tracklite.sdk.internal.queue.RoomEventQueue
import dev.tracklite.sdk.internal.repository.DefaultEventRepository
import dev.tracklite.sdk.model.TrackLiteEvent
import dev.tracklite.sdk.model.TrackLiteConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withTimeout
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

    @Test
    fun trackThenFlushSerializesPersistenceBeforeUpload() = runBlocking {
        val sdkManager = TrackLiteManager(
            context = ApplicationProvider.getApplicationContext(),
            config = TrackLiteConfig(apiKey = "test", batchSize = 20),
            repository = repository,
            analyticsApi = FakeAnalyticsApi(failureRate = 0.0, networkDelayMillis = 0L),
            dispatcher = Dispatchers.IO,
        )

        sdkManager.track("button_clicked", mapOf("screen" to "Home"))
        sdkManager.flush()

        val sentEvents = withTimeout(5_000L) {
            database.eventDao()
                .observeEventsByStatus(EventStatus.SENT)
                .first { events -> events.size == 1 }
        }
        assertEquals(1, sentEvents.size)
        sdkManager.shutdown()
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
