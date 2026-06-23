package bitfuse.tracklite.sdk.internal

import android.content.Context
import bitfuse.tracklite.sdk.internal.network.FakeNetworkMonitor
import bitfuse.tracklite.sdk.internal.repository.EventStatistics
import bitfuse.tracklite.sdk.internal.repository.EventRepository
import bitfuse.tracklite.sdk.internal.util.TrackLiteStateStore
import bitfuse.tracklite.sdk.internal.worker.UploadScheduler
import bitfuse.tracklite.sdk.model.TrackLiteConfig
import bitfuse.tracklite.sdk.model.TrackLiteEvent
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TrackLiteManagerTest {
    @Test
    fun `initialization schedules periodic work and flush follows event persistence`() = runTest {
        val context = mockk<Context>()
        val repository = mockk<EventRepository>()
        val scheduler = mockk<UploadScheduler>()
        val networkMonitor = FakeNetworkMonitor(initiallyOnline = false)
        val stateStore = FakeStateStore()
        val config = TrackLiteConfig(apiKey = "test")
        val operations = mutableListOf<String>()
        every { context.applicationContext } returns context
        every { scheduler.schedulePeriodic(config) } returns Unit
        every { scheduler.enqueueImmediate(config) } answers {
            operations += "flush"
        }
        every { scheduler.cancelAll() } returns Unit
        every { repository.observeStatistics() } returns MutableStateFlow(EventStatistics.EMPTY)
        coEvery { repository.saveEvent(any()) } coAnswers {
            operations += "persist"
        }
        val manager = TrackLiteManager(
            context = context,
            config = config,
            repository = repository,
            uploadScheduler = scheduler,
            networkMonitor = networkMonitor,
            stateStore = stateStore,
            dispatcher = StandardTestDispatcher(testScheduler),
        )

        manager.track("button_clicked", emptyMap())
        manager.flush()
        advanceUntilIdle()

        assertEquals(listOf("persist", "flush"), operations)
        verify(exactly = 1) { scheduler.schedulePeriodic(config) }

        manager.shutdown()
        verify(exactly = 1) { scheduler.cancelAll() }
    }

    @Test
    fun `user identity is snapshotted into events and clear affects future events`() = runTest {
        val context = mockk<Context>()
        val repository = mockk<EventRepository>()
        val scheduler = mockk<UploadScheduler>(relaxed = true)
        val capturedEvents = mutableListOf<TrackLiteEvent>()
        every { context.applicationContext } returns context
        every { repository.observeStatistics() } returns MutableStateFlow(EventStatistics.EMPTY)
        coEvery { repository.saveEvent(capture(capturedEvents)) } returns Unit
        val manager = TrackLiteManager(
            context = context,
            config = TrackLiteConfig(apiKey = "test"),
            repository = repository,
            uploadScheduler = scheduler,
            networkMonitor = FakeNetworkMonitor(initiallyOnline = false),
            stateStore = FakeStateStore(),
            dispatcher = StandardTestDispatcher(testScheduler),
        )

        manager.setUserId("user_123")
        manager.track("identified_event", emptyMap())
        manager.clearUser()
        manager.track("anonymous_event", emptyMap())
        advanceUntilIdle()

        assertEquals(listOf("user_123", null), capturedEvents.map(TrackLiteEvent::userId))
        assertEquals(null, manager.debugState.value.currentUserId)
        manager.shutdown()
    }

    @Test
    fun `debug state combines statistics user upload time and connectivity`() = runTest {
        val context = mockk<Context>()
        val repository = mockk<EventRepository>()
        val scheduler = mockk<UploadScheduler>(relaxed = true)
        val statistics = MutableStateFlow(EventStatistics.EMPTY)
        val networkMonitor = FakeNetworkMonitor(initiallyOnline = false)
        val stateStore = FakeStateStore()
        every { context.applicationContext } returns context
        every { repository.observeStatistics() } returns statistics
        val manager = TrackLiteManager(
            context = context,
            config = TrackLiteConfig(apiKey = "test"),
            repository = repository,
            uploadScheduler = scheduler,
            networkMonitor = networkMonitor,
            stateStore = stateStore,
            dispatcher = StandardTestDispatcher(testScheduler),
        )
        advanceUntilIdle()

        manager.setUserId("user_7")
        statistics.value = EventStatistics(10, 2, 1, 6, 1)
        stateStore.recordUpload(123L)
        networkMonitor.setOnline(true)
        advanceUntilIdle()

        with(manager.debugState.value) {
            assertEquals(10L, totalEvents)
            assertEquals(2L, pendingEvents)
            assertEquals(1L, sendingEvents)
            assertEquals(6L, sentEvents)
            assertEquals(1L, failedEvents)
            assertEquals("user_7", currentUserId)
            assertEquals(123L, lastUploadTimeMillis)
            assertEquals(true, isOnline)
            assertEquals(true, isInitialized)
        }
        verify(exactly = 1) { scheduler.enqueueImmediate(any()) }
        manager.shutdown()
    }

    private class FakeStateStore : TrackLiteStateStore {
        private val uploadState = MutableStateFlow<Long?>(null)

        override val lastUploadTimeMillis: StateFlow<Long?> = uploadState

        override fun recordUpload(timestampMillis: Long) {
            uploadState.value = timestampMillis
        }
    }
}
