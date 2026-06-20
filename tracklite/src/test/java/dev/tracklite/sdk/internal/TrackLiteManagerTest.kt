package dev.tracklite.sdk.internal

import android.content.Context
import dev.tracklite.sdk.internal.repository.EventRepository
import dev.tracklite.sdk.internal.worker.UploadScheduler
import dev.tracklite.sdk.model.TrackLiteConfig
import io.mockk.coEvery
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import kotlinx.coroutines.ExperimentalCoroutinesApi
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
        val config = TrackLiteConfig(apiKey = "test")
        val operations = mutableListOf<String>()
        every { context.applicationContext } returns context
        every { scheduler.schedulePeriodic(config) } returns Unit
        every { scheduler.enqueueImmediate(config) } answers {
            operations += "flush"
        }
        every { scheduler.cancelAll() } returns Unit
        coEvery { repository.saveEvent(any()) } coAnswers {
            operations += "persist"
        }
        val manager = TrackLiteManager(
            context = context,
            config = config,
            repository = repository,
            uploadScheduler = scheduler,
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
}
