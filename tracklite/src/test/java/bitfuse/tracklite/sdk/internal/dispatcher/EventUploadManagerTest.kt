package bitfuse.tracklite.sdk.internal.dispatcher

import bitfuse.tracklite.sdk.internal.network.AnalyticsApi
import bitfuse.tracklite.sdk.internal.network.EventDto
import bitfuse.tracklite.sdk.internal.network.UploadResponse
import bitfuse.tracklite.sdk.internal.repository.EventRepository
import bitfuse.tracklite.sdk.model.TrackLiteEvent
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.coVerifyOrder
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class EventUploadManagerTest {
    private val repository = mockk<EventRepository>()
    private val analyticsApi = mockk<AnalyticsApi>()

    @Test
    fun `one hundred events upload as five successful batches`() = runTest {
        val events = (1..100).map(::event)
        val uploadedBatches = mutableListOf<List<EventDto>>()
        coEvery { repository.getPendingEvents(Int.MAX_VALUE) } returns events
        coEvery { repository.markSending(any()) } answers { firstArg<List<String>>().size }
        coEvery { repository.markSent(any()) } answers { firstArg<List<String>>().size }
        coEvery { analyticsApi.uploadEvents(capture(uploadedBatches)) } answers {
            UploadResponse.success(firstArg<List<EventDto>>().map(EventDto::id))
        }

        val result = manager(batchSize = 20).uploadPendingEvents()

        assertEquals(100, result.attemptedCount)
        assertEquals(100, result.sentCount)
        assertEquals(0, result.failedCount)
        assertEquals(5, result.batchCount)
        assertTrue(result.isSuccessful)
        assertEquals(listOf(20, 20, 20, 20, 20), uploadedBatches.map(List<EventDto>::size))
        coVerify(exactly = 5) { repository.markSending(any()) }
        coVerify(exactly = 5) { repository.markSent(any()) }
        coVerify(exactly = 0) { repository.markFailed(any()) }
    }

    @Test
    fun `server failure marks the complete batch failed`() = runTest {
        val events = (1..3).map(::event)
        coEvery { repository.getPendingEvents(Int.MAX_VALUE) } returns events
        coEvery { repository.markSending(any()) } returns 3
        coEvery { repository.markFailed(any()) } returns 3
        coEvery { analyticsApi.uploadEvents(any()) } returns UploadResponse.failure("HTTP 503")

        val result = manager(batchSize = 20).uploadPendingEvents()

        assertEquals(0, result.sentCount)
        assertEquals(3, result.failedCount)
        assertFalse(result.isSuccessful)
        coVerifyOrder {
            repository.markSending(events.map(TrackLiteEvent::id))
            analyticsApi.uploadEvents(any())
            repository.markFailed(events.map(TrackLiteEvent::id))
        }
        coVerify(exactly = 0) { repository.markSent(any()) }
    }

    @Test
    fun `transport exception is converted to failed delivery state`() = runTest {
        val events = listOf(event(1))
        coEvery { repository.getPendingEvents(Int.MAX_VALUE) } returns events
        coEvery { repository.markSending(any()) } returns 1
        coEvery { repository.markFailed(any()) } returns 1
        coEvery { analyticsApi.uploadEvents(any()) } throws IllegalStateException("offline")

        val result = manager(batchSize = 20).uploadPendingEvents()

        assertEquals(1, result.failedCount)
        coVerify(exactly = 1) { repository.markFailed(listOf("event-1")) }
    }

    @Test
    fun `partial acknowledgement keeps entire batch retryable`() = runTest {
        val events = listOf(event(1), event(2))
        coEvery { repository.getPendingEvents(Int.MAX_VALUE) } returns events
        coEvery { repository.markSending(any()) } returns 2
        coEvery { repository.markFailed(any()) } returns 2
        coEvery { analyticsApi.uploadEvents(any()) } returns UploadResponse.success(
            eventIds = listOf("event-1"),
        )

        val result = manager(batchSize = 20).uploadPendingEvents()

        assertEquals(0, result.sentCount)
        assertEquals(2, result.failedCount)
        coVerify(exactly = 1) { repository.markFailed(events.map(TrackLiteEvent::id)) }
    }

    @Test
    fun `empty queue performs no upload request`() = runTest {
        coEvery { repository.getPendingEvents(Int.MAX_VALUE) } returns emptyList()

        val result = manager(batchSize = 20).uploadPendingEvents()

        assertEquals(UploadSummary(0, 0, 0, 0), result)
        coVerify(exactly = 0) { analyticsApi.uploadEvents(any()) }
        coVerify(exactly = 0) { repository.markSending(any()) }
    }

    private fun manager(batchSize: Int) = EventUploadManager(
        repository = repository,
        analyticsApi = analyticsApi,
        batchSize = batchSize,
    )

    private fun event(number: Int) = TrackLiteEvent(
        id = "event-$number",
        eventName = "test_event",
        timestamp = number.toLong(),
        userId = null,
        properties = mapOf("number" to number.toString()),
    )
}
