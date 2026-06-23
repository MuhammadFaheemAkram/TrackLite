package bitfuse.tracklite.sdk.internal.repository

import app.cash.turbine.test
import bitfuse.tracklite.sdk.internal.database.EventEntity
import bitfuse.tracklite.sdk.internal.database.EventStatisticsEntity
import bitfuse.tracklite.sdk.internal.database.EventStatus
import bitfuse.tracklite.sdk.internal.mapper.EventMapper
import bitfuse.tracklite.sdk.internal.mapper.JsonEventPayloadCodec
import bitfuse.tracklite.sdk.internal.queue.EventQueue
import bitfuse.tracklite.sdk.model.TrackLiteEvent
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DefaultEventRepositoryTest {
    private val queue = mockk<EventQueue>()
    private val repository = DefaultEventRepository(queue, EventMapper())

    @Test
    fun `save maps and enqueues a new pending event`() = runTest {
        val event = testEvent()
        coEvery { queue.enqueue(any()) } returns Unit

        repository.saveEvent(event)

        coVerify(exactly = 1) {
            queue.enqueue(
                match { entity ->
                    entity.id == event.id &&
                        entity.status == EventStatus.PENDING &&
                        entity.retryCount == 0
                },
            )
        }
    }

    @Test
    fun `pending queue entities are mapped to public event models`() = runTest {
        coEvery { queue.pending(20) } returns listOf(testEntity())

        val events = repository.getPendingEvents(20)

        assertEquals(listOf(testEvent()), events)
    }

    @Test
    fun `event flow preserves persisted status and retry count`() = runTest {
        every { queue.observe() } returns flowOf(
            listOf(testEntity(status = EventStatus.FAILED, retryCount = 3)),
        )

        repository.observeEvents().test {
            val queuedEvent = awaitItem().single()
            assertEquals(EventStatus.FAILED, queuedEvent.status)
            assertEquals(3, queuedEvent.retryCount)
            assertEquals(testEvent(), queuedEvent.event)
            awaitComplete()
        }
    }

    @Test
    fun `statistics flow maps database aggregate`() = runTest {
        every { queue.observeStatistics() } returns flowOf(
            EventStatisticsEntity(
                totalCount = 10,
                pendingCount = 2,
                sendingCount = 1,
                sentCount = 6,
                failedCount = 1,
            ),
        )

        repository.observeStatistics().test {
            assertEquals(EventStatistics(10, 2, 1, 6, 1), awaitItem())
            awaitComplete()
        }
    }

    @Test
    fun `delivery state changes are delegated to queue`() = runTest {
        val ids = listOf("event-1")
        coEvery { queue.markSending(ids) } returns 1
        coEvery { queue.markSent(ids) } returns 1
        coEvery { queue.markFailed(ids) } returns 1
        coEvery { queue.retryFailed(4) } returns 1
        coEvery { queue.countRetryableFailed(4) } returns 1
        coEvery { queue.recoverSending() } returns 1

        assertEquals(1, repository.markSending(ids))
        assertEquals(1, repository.markSent(ids))
        assertEquals(1, repository.markFailed(ids))
        assertEquals(1, repository.retryFailedEvents(4))
        assertEquals(1, repository.countRetryableFailedEvents(4))
        assertEquals(1, repository.recoverSendingEvents())
    }

    private fun testEvent() = TrackLiteEvent(
        id = "event-1",
        eventName = "purchase",
        timestamp = 123L,
        userId = "user-7",
        properties = mapOf("currency" to "USD"),
    )

    private fun testEntity(
        status: EventStatus = EventStatus.PENDING,
        retryCount: Int = 0,
    ) = EventEntity(
        id = "event-1",
        eventName = "purchase",
        timestamp = 123L,
        userId = "user-7",
        payload = JsonEventPayloadCodec.encode(mapOf("currency" to "USD")),
        status = status,
        retryCount = retryCount,
    )
}
