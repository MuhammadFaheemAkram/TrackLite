package bitfuse.tracklite.sdk.internal.repository

import bitfuse.tracklite.sdk.internal.mapper.EventMapper
import bitfuse.tracklite.sdk.internal.queue.EventQueue
import bitfuse.tracklite.sdk.internal.queue.QueuedEvent
import bitfuse.tracklite.sdk.model.TrackLiteEvent
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

internal class DefaultEventRepository(
    private val eventQueue: EventQueue,
    private val eventMapper: EventMapper = EventMapper(),
) : EventRepository {
    override suspend fun saveEvent(event: TrackLiteEvent) {
        eventQueue.enqueue(eventMapper.toEntity(event))
    }

    override suspend fun getPendingEvents(limit: Int): List<TrackLiteEvent> =
        eventQueue.pending(limit).map { eventMapper.toQueuedEvent(it).event }

    override fun observeEvents(): Flow<List<QueuedEvent>> =
        eventQueue.observe().map { entities -> entities.map(eventMapper::toQueuedEvent) }

    override fun observeStatistics(): Flow<EventStatistics> =
        eventQueue.observeStatistics().map { statistics ->
            EventStatistics(
                totalCount = statistics.totalCount,
                pendingCount = statistics.pendingCount,
                sendingCount = statistics.sendingCount,
                sentCount = statistics.sentCount,
                failedCount = statistics.failedCount,
            )
        }

    override suspend fun markSending(eventIds: List<String>): Int =
        eventQueue.markSending(eventIds)

    override suspend fun markSent(eventIds: List<String>): Int =
        eventQueue.markSent(eventIds)

    override suspend fun markFailed(eventIds: List<String>): Int =
        eventQueue.markFailed(eventIds)

    override suspend fun retryFailedEvents(maxRetryCount: Int): Int =
        eventQueue.retryFailed(maxRetryCount)

    override suspend fun countRetryableFailedEvents(maxRetryCount: Int): Int =
        eventQueue.countRetryableFailed(maxRetryCount)

    override suspend fun recoverSendingEvents(): Int = eventQueue.recoverSending()
}
