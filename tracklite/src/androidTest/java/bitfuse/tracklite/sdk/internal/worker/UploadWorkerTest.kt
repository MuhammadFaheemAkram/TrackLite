package bitfuse.tracklite.sdk.internal.worker

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.work.Data
import androidx.work.ListenableWorker
import androidx.work.testing.TestListenableWorkerBuilder
import bitfuse.tracklite.sdk.internal.database.EventEntity
import bitfuse.tracklite.sdk.internal.database.EventStatus
import bitfuse.tracklite.sdk.internal.database.TrackLiteDatabase
import bitfuse.tracklite.sdk.internal.database.TrackLiteDatabaseProvider
import bitfuse.tracklite.sdk.internal.util.TrackLiteStateStoreProvider
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class UploadWorkerTest {
    private lateinit var context: Context
    private lateinit var database: TrackLiteDatabase

    @Before
    fun setUp() = runBlocking {
        context = ApplicationProvider.getApplicationContext()
        TrackLiteDatabaseProvider.resetForTests()
        TrackLiteStateStoreProvider.resetForTests(context)
        database = TrackLiteDatabaseProvider.get(context)
        database.eventDao().deleteAll()
    }

    @After
    fun tearDown() {
        TrackLiteDatabaseProvider.resetForTests()
        TrackLiteStateStoreProvider.resetForTests(context)
    }

    @Test
    fun successfulUploadReturnsSuccessAndMarksEventSent() = runBlocking {
        database.eventDao().insert(event())

        val result = worker(failureRate = 0.0).doWork()

        assertResultType(ListenableWorker.Result.success(), result)
        assertEquals(EventStatus.SENT, database.eventDao().getEvent(EVENT_ID)?.status)
        assertEquals(1, result.outputData.getInt(UploadWorker.KEY_SENT_COUNT, -1))
        val lastUploadTime = TrackLiteStateStoreProvider.get(context).lastUploadTimeMillis.value
        assertEquals(true, lastUploadTime != null && lastUploadTime > 0)
    }

    @Test
    fun failedUploadReturnsRetryAndIncrementsRetryCount() = runBlocking {
        database.eventDao().insert(event())

        val result = worker(failureRate = 1.0, maxRetryCount = 2).doWork()

        assertResultType(ListenableWorker.Result.retry(), result)
        assertEquals(EventStatus.FAILED, database.eventDao().getEvent(EVENT_ID)?.status)
        assertEquals(1, database.eventDao().getEvent(EVENT_ID)?.retryCount)
    }

    @Test
    fun retriedWorkerRequeuesFailedEventAndCanRecover() = runBlocking {
        database.eventDao().insert(event())
        val firstResult = worker(failureRate = 1.0, maxRetryCount = 2).doWork()

        val retryResult = worker(failureRate = 0.0, maxRetryCount = 2).doWork()

        assertResultType(ListenableWorker.Result.retry(), firstResult)
        assertResultType(ListenableWorker.Result.success(), retryResult)
        assertEquals(EventStatus.SENT, database.eventDao().getEvent(EVENT_ID)?.status)
        assertEquals(1, database.eventDao().getEvent(EVENT_ID)?.retryCount)
    }

    @Test
    fun exhaustedEventReturnsTerminalFailure() = runBlocking {
        database.eventDao().insert(event(retryCount = 1))

        val result = worker(failureRate = 1.0, maxRetryCount = 2).doWork()

        assertResultType(ListenableWorker.Result.failure(), result)
        assertEquals(EventStatus.FAILED, database.eventDao().getEvent(EVENT_ID)?.status)
        assertEquals(2, database.eventDao().getEvent(EVENT_ID)?.retryCount)
    }

    @Test
    fun interruptedSendingEventIsRecoveredAndUploaded() = runBlocking {
        database.eventDao().insert(event(status = EventStatus.SENDING))

        val result = worker(failureRate = 0.0).doWork()

        assertResultType(ListenableWorker.Result.success(), result)
        assertEquals(EventStatus.SENT, database.eventDao().getEvent(EVENT_ID)?.status)
    }

    private fun worker(
        failureRate: Double,
        maxRetryCount: Int = 4,
    ): UploadWorker {
        val input = Data.Builder()
            .putInt(UploadWorker.KEY_BATCH_SIZE, 20)
            .putInt(UploadWorker.KEY_MAX_RETRY_COUNT, maxRetryCount)
            .putDouble(UploadWorker.KEY_FAKE_FAILURE_RATE, failureRate)
            .putLong(UploadWorker.KEY_FAKE_NETWORK_DELAY_MILLIS, 0L)
            .build()
        return TestListenableWorkerBuilder<UploadWorker>(
            context = context,
            inputData = input,
        ).build()
    }

    private fun event(
        retryCount: Int = 0,
        status: EventStatus = EventStatus.PENDING,
    ) = EventEntity(
        id = EVENT_ID,
        eventName = "worker_test",
        timestamp = 1L,
        userId = null,
        payload = "{}",
        status = status,
        retryCount = retryCount,
    )

    private fun assertResultType(
        expected: ListenableWorker.Result,
        actual: ListenableWorker.Result,
    ) {
        assertEquals(expected::class, actual::class)
    }

    private companion object {
        const val EVENT_ID = "worker-event"
    }
}
