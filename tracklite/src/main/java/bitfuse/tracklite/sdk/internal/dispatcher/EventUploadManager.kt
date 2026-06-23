package bitfuse.tracklite.sdk.internal.dispatcher

import bitfuse.tracklite.sdk.internal.mapper.EventDtoMapper
import bitfuse.tracklite.sdk.internal.network.AnalyticsApi
import bitfuse.tracklite.sdk.internal.network.UploadResponse
import bitfuse.tracklite.sdk.internal.queue.EventBatcher
import bitfuse.tracklite.sdk.internal.repository.EventRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class EventUploadManager(
    private val repository: EventRepository,
    private val analyticsApi: AnalyticsApi,
    batchSize: Int,
    private val dtoMapper: EventDtoMapper = EventDtoMapper(),
) {
    private val batcher = EventBatcher(batchSize)
    private val uploadMutex = Mutex()

    suspend fun uploadPendingEvents(): UploadSummary = uploadMutex.withLock {
        val pendingEvents = repository.getPendingEvents(limit = Int.MAX_VALUE)
        val batches = batcher.batch(pendingEvents)
        var sentCount = 0
        var failedCount = 0

        batches.forEach { batch ->
            val eventIds = batch.map { it.id }
            repository.markSending(eventIds)

            val response = try {
                analyticsApi.uploadEvents(batch.map(dtoMapper::toDto))
            } catch (cancellation: CancellationException) {
                repository.markFailed(eventIds)
                throw cancellation
            } catch (error: Exception) {
                UploadResponse.failure(error.message ?: "Unexpected upload failure")
            }

            val fullyAccepted = response.isSuccessful &&
                response.acceptedEventIds.toSet().containsAll(eventIds)
            if (fullyAccepted) {
                repository.markSent(eventIds)
                sentCount += batch.size
            } else {
                repository.markFailed(eventIds)
                failedCount += batch.size
            }
        }

        UploadSummary(
            attemptedCount = pendingEvents.size,
            sentCount = sentCount,
            failedCount = failedCount,
            batchCount = batches.size,
        )
    }
}
