package bitfuse.tracklite.sdk.internal.worker

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.Data
import androidx.work.WorkerParameters
import bitfuse.tracklite.sdk.internal.database.TrackLiteDatabaseProvider
import bitfuse.tracklite.sdk.internal.dispatcher.EventUploadManager
import bitfuse.tracklite.sdk.internal.mapper.EventMapper
import bitfuse.tracklite.sdk.internal.network.FakeAnalyticsApi
import bitfuse.tracklite.sdk.internal.queue.RoomEventQueue
import bitfuse.tracklite.sdk.internal.repository.DefaultEventRepository
import bitfuse.tracklite.sdk.internal.util.TrackLiteStateStoreProvider
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

internal class UploadWorker(
    appContext: Context,
    workerParameters: WorkerParameters,
) : CoroutineWorker(appContext, workerParameters) {
    override suspend fun doWork(): Result = workerMutex.withLock {
        val config = readConfig() ?: return@withLock Result.failure()
        val eventDao = TrackLiteDatabaseProvider.get(applicationContext).eventDao()
        val repository = DefaultEventRepository(
            eventQueue = RoomEventQueue(eventDao),
            eventMapper = EventMapper(),
        )

        try {
            repository.recoverSendingEvents()
            repository.retryFailedEvents(config.maxRetryCount)
            val summary = EventUploadManager(
                repository = repository,
                analyticsApi = FakeAnalyticsApi(
                    failureRate = config.fakeFailureRate,
                    networkDelayMillis = config.fakeNetworkDelayMillis,
                ),
                batchSize = config.batchSize,
            ).uploadPendingEvents()

            if (summary.attemptedCount > 0) {
                TrackLiteStateStoreProvider.get(applicationContext)
                    .recordUpload(System.currentTimeMillis())
            }

            val output = Data.Builder()
                .putInt(KEY_SENT_COUNT, summary.sentCount)
                .putInt(KEY_FAILED_COUNT, summary.failedCount)
                .putInt(KEY_BATCH_COUNT, summary.batchCount)
                .build()
            val hasRetryableFailures =
                repository.countRetryableFailedEvents(config.maxRetryCount) > 0

            when {
                summary.failedCount == 0 -> Result.success(output)
                hasRetryableFailures -> Result.retry()
                else -> Result.failure(output)
            }
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            if (runAttemptCount < config.maxRetryCount - 1) {
                Result.retry()
            } else {
                Result.failure()
            }
        }
    }

    private fun readConfig(): WorkerConfig? {
        val batchSize = inputData.getInt(KEY_BATCH_SIZE, DEFAULT_BATCH_SIZE)
        val maxRetryCount = inputData.getInt(KEY_MAX_RETRY_COUNT, DEFAULT_MAX_RETRY_COUNT)
        val failureRate = inputData.getDouble(KEY_FAKE_FAILURE_RATE, DEFAULT_FAKE_FAILURE_RATE)
        val networkDelayMillis = inputData.getLong(
            KEY_FAKE_NETWORK_DELAY_MILLIS,
            DEFAULT_FAKE_NETWORK_DELAY_MILLIS,
        )
        if (
            batchSize <= 0 ||
            maxRetryCount <= 0 ||
            failureRate !in 0.0..1.0 ||
            networkDelayMillis < 0
        ) {
            return null
        }
        return WorkerConfig(
            batchSize = batchSize,
            maxRetryCount = maxRetryCount,
            fakeFailureRate = failureRate,
            fakeNetworkDelayMillis = networkDelayMillis,
        )
    }

    private data class WorkerConfig(
        val batchSize: Int,
        val maxRetryCount: Int,
        val fakeFailureRate: Double,
        val fakeNetworkDelayMillis: Long,
    )

    internal companion object {
        const val KEY_BATCH_SIZE = "tracklite.batch_size"
        const val KEY_MAX_RETRY_COUNT = "tracklite.max_retry_count"
        const val KEY_FAKE_FAILURE_RATE = "tracklite.fake_failure_rate"
        const val KEY_FAKE_NETWORK_DELAY_MILLIS = "tracklite.fake_network_delay_millis"
        const val KEY_SENT_COUNT = "tracklite.sent_count"
        const val KEY_FAILED_COUNT = "tracklite.failed_count"
        const val KEY_BATCH_COUNT = "tracklite.batch_count"

        const val DEFAULT_BATCH_SIZE = 20
        const val DEFAULT_MAX_RETRY_COUNT = 4
        const val DEFAULT_FAKE_FAILURE_RATE = 0.1
        const val DEFAULT_FAKE_NETWORK_DELAY_MILLIS = 500L

        private val workerMutex = Mutex()
    }
}
