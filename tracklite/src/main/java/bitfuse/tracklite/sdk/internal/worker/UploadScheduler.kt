package bitfuse.tracklite.sdk.internal.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.Constraints
import androidx.work.Data
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequest
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import bitfuse.tracklite.sdk.internal.retry.ExponentialBackoffRetryPolicy
import bitfuse.tracklite.sdk.model.TrackLiteConfig
import java.util.concurrent.TimeUnit

internal class UploadScheduler(
    context: Context,
    private val workManager: WorkManager = WorkManager.getInstance(context.applicationContext),
) {
    fun schedulePeriodic(config: TrackLiteConfig) {
        workManager.enqueueUniquePeriodicWork(
            PERIODIC_WORK_NAME,
            ExistingPeriodicWorkPolicy.UPDATE,
            createPeriodicRequest(config),
        )
    }

    fun enqueueImmediate(config: TrackLiteConfig) {
        workManager.enqueueUniqueWork(
            IMMEDIATE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            createImmediateRequest(config),
        )
    }

    fun cancelAll() {
        workManager.cancelUniqueWork(IMMEDIATE_WORK_NAME)
        workManager.cancelUniqueWork(PERIODIC_WORK_NAME)
    }

    internal fun createImmediateRequest(config: TrackLiteConfig): OneTimeWorkRequest =
        OneTimeWorkRequestBuilder<UploadWorker>()
            .setConstraints(networkConstraints())
            .setInputData(inputData(config))
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                ExponentialBackoffRetryPolicy.DEFAULT_INITIAL_DELAY_MILLIS,
                TimeUnit.MILLISECONDS,
            )
            .addTag(UPLOAD_WORK_TAG)
            .build()

    internal fun createPeriodicRequest(config: TrackLiteConfig): PeriodicWorkRequest =
        PeriodicWorkRequestBuilder<UploadWorker>(
            config.flushIntervalMinutes,
            TimeUnit.MINUTES,
        )
            .setConstraints(networkConstraints())
            .setInputData(inputData(config))
            .setBackoffCriteria(
                BackoffPolicy.EXPONENTIAL,
                ExponentialBackoffRetryPolicy.DEFAULT_INITIAL_DELAY_MILLIS,
                TimeUnit.MILLISECONDS,
            )
            .addTag(UPLOAD_WORK_TAG)
            .build()

    private fun inputData(config: TrackLiteConfig): Data = Data.Builder()
        .putInt(UploadWorker.KEY_BATCH_SIZE, config.batchSize)
        .putInt(UploadWorker.KEY_MAX_RETRY_COUNT, config.maxRetryCount)
        .build()

    private fun networkConstraints(): Constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

    internal companion object {
        const val IMMEDIATE_WORK_NAME = "tracklite.immediate-upload"
        const val PERIODIC_WORK_NAME = "tracklite.periodic-upload"
        const val UPLOAD_WORK_TAG = "tracklite.upload"
    }
}
