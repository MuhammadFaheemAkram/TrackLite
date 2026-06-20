package dev.tracklite.sdk.internal.queue

import dev.tracklite.sdk.internal.database.EventEntity
import kotlinx.coroutines.flow.Flow

internal interface EventQueue {
    suspend fun enqueue(event: EventEntity)

    suspend fun pending(limit: Int): List<EventEntity>

    fun observe(): Flow<List<EventEntity>>

    suspend fun markSending(ids: List<String>): Int

    suspend fun markSent(ids: List<String>): Int

    suspend fun markFailed(ids: List<String>): Int

    suspend fun retryFailed(maxRetryCount: Int): Int

    suspend fun countRetryableFailed(maxRetryCount: Int): Int

    suspend fun recoverSending(): Int
}
