package bitfuse.tracklite.sdk.internal.queue

import bitfuse.tracklite.sdk.internal.database.EventDao
import bitfuse.tracklite.sdk.internal.database.EventEntity
import bitfuse.tracklite.sdk.internal.database.EventStatus
import bitfuse.tracklite.sdk.internal.database.EventStatisticsEntity
import kotlinx.coroutines.flow.Flow

internal class RoomEventQueue(
    private val eventDao: EventDao,
) : EventQueue {
    override suspend fun enqueue(event: EventEntity) {
        eventDao.insert(event)
    }

    override suspend fun pending(limit: Int): List<EventEntity> {
        require(limit > 0) { "limit must be greater than zero" }
        return eventDao.getEventsByStatus(EventStatus.PENDING, limit)
    }

    override fun observe(): Flow<List<EventEntity>> = eventDao.observeEvents()

    override fun observeStatistics(): Flow<EventStatisticsEntity> = eventDao.observeStatistics()

    override suspend fun markSending(ids: List<String>): Int =
        updateStatus(ids, EventStatus.SENDING)

    override suspend fun markSent(ids: List<String>): Int =
        updateStatus(ids, EventStatus.SENT)

    override suspend fun markFailed(ids: List<String>): Int =
        if (ids.isEmpty()) 0 else eventDao.markFailed(ids)

    override suspend fun retryFailed(maxRetryCount: Int): Int =
        eventDao.retryFailedEvents(maxRetryCount)

    override suspend fun countRetryableFailed(maxRetryCount: Int): Int =
        eventDao.countRetryableFailedEvents(maxRetryCount)

    override suspend fun recoverSending(): Int = eventDao.recoverSendingEvents()

    private suspend fun updateStatus(ids: List<String>, status: EventStatus): Int =
        if (ids.isEmpty()) 0 else eventDao.updateStatus(ids, status)
}
