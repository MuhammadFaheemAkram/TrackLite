package bitfuse.tracklite.sdk.internal.worker

import android.content.Context
import androidx.work.BackoffPolicy
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequest
import androidx.work.Operation
import androidx.work.PeriodicWorkRequest
import androidx.work.WorkManager
import bitfuse.tracklite.sdk.model.TrackLiteConfig
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UploadSchedulerTest {
    private val workManager = mockk<WorkManager>()
    private val scheduler = UploadScheduler(
        context = mockk<Context>(relaxed = true),
        workManager = workManager,
    )
    private val operation = mockk<Operation>()
    private val config = TrackLiteConfig(
        apiKey = "test",
        batchSize = 25,
        flushIntervalMinutes = 30,
        maxRetryCount = 5,
    )

    @Test
    fun `manual flush replaces unique immediate work`() {
        val request = slot<OneTimeWorkRequest>()
        every {
            workManager.enqueueUniqueWork(
                UploadScheduler.IMMEDIATE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                capture(request),
            )
        } returns operation

        scheduler.enqueueImmediate(config)

        assertRequestConfiguration(request.captured)
    }

    @Test
    fun `periodic schedule updates unique work at configured interval`() {
        val request = slot<PeriodicWorkRequest>()
        every {
            workManager.enqueueUniquePeriodicWork(
                UploadScheduler.PERIODIC_WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                capture(request),
            )
        } returns operation

        scheduler.schedulePeriodic(config)

        assertRequestConfiguration(request.captured)
        assertEquals(
            TimeUnit.MINUTES.toMillis(30),
            request.captured.workSpec.intervalDuration,
        )
    }

    @Test
    fun `shutdown cancels immediate and periodic work`() {
        every { workManager.cancelUniqueWork(any()) } returns operation

        scheduler.cancelAll()

        verify(exactly = 1) {
            workManager.cancelUniqueWork(UploadScheduler.IMMEDIATE_WORK_NAME)
        }
        verify(exactly = 1) {
            workManager.cancelUniqueWork(UploadScheduler.PERIODIC_WORK_NAME)
        }
    }

    private fun assertRequestConfiguration(request: androidx.work.WorkRequest) {
        assertTrue(UploadScheduler.UPLOAD_WORK_TAG in request.tags)
        assertEquals(NetworkType.CONNECTED, request.workSpec.constraints.requiredNetworkType)
        assertEquals(BackoffPolicy.EXPONENTIAL, request.workSpec.backoffPolicy)
        assertEquals(TimeUnit.MINUTES.toMillis(1), request.workSpec.backoffDelayDuration)
        assertEquals(25, request.workSpec.input.getInt(UploadWorker.KEY_BATCH_SIZE, -1))
        assertEquals(5, request.workSpec.input.getInt(UploadWorker.KEY_MAX_RETRY_COUNT, -1))
    }
}
