package bitfuse.tracklite.sdk.internal.queue

import bitfuse.tracklite.sdk.internal.database.EventEntity
import bitfuse.tracklite.sdk.internal.database.EventStatisticsEntity
import kotlinx.coroutines.flow.Flow

internal interface EventQueue {
    suspend fun enqueue(event: EventEntity)

    suspend fun pending(limit: Int): List<EventEntity>

    fun observe(): Flow<List<EventEntity>>

    fun observeStatistics(): Flow<EventStatisticsEntity>

    suspend fun markSending(ids: List<String>): Int

    suspend fun markSent(ids: List<String>): Int

    suspend fun markFailed(ids: List<String>): Int

    suspend fun retryFailed(maxRetryCount: Int): Int

    suspend fun countRetryableFailed(maxRetryCount: Int): Int

    suspend fun recoverSending(): Int
}
