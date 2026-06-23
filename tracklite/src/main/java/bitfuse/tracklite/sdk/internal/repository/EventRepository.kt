package bitfuse.tracklite.sdk.internal.repository

import bitfuse.tracklite.sdk.internal.queue.QueuedEvent
import bitfuse.tracklite.sdk.model.TrackLiteEvent
import kotlinx.coroutines.flow.Flow

internal interface EventRepository {
    suspend fun saveEvent(event: TrackLiteEvent)

    suspend fun getPendingEvents(limit: Int): List<TrackLiteEvent>

    fun observeEvents(): Flow<List<QueuedEvent>>

    fun observeStatistics(): Flow<EventStatistics>

    suspend fun markSending(eventIds: List<String>): Int

    suspend fun markSent(eventIds: List<String>): Int

    suspend fun markFailed(eventIds: List<String>): Int

    suspend fun retryFailedEvents(maxRetryCount: Int): Int

    suspend fun countRetryableFailedEvents(maxRetryCount: Int): Int

    suspend fun recoverSendingEvents(): Int
}
