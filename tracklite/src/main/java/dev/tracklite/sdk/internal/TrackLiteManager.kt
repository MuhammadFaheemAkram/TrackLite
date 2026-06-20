package dev.tracklite.sdk.internal

import android.content.Context
import android.util.Log
import dev.tracklite.sdk.internal.database.TrackLiteDatabaseProvider
import dev.tracklite.sdk.internal.dispatcher.EventUploadManager
import dev.tracklite.sdk.internal.mapper.EventMapper
import dev.tracklite.sdk.internal.network.AnalyticsApi
import dev.tracklite.sdk.internal.network.FakeAnalyticsApi
import dev.tracklite.sdk.internal.queue.RoomEventQueue
import dev.tracklite.sdk.internal.repository.DefaultEventRepository
import dev.tracklite.sdk.internal.repository.EventRepository
import dev.tracklite.sdk.model.TrackLiteConfig
import dev.tracklite.sdk.model.TrackLiteEvent
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch

/**
 * Internal coordinator behind the stable public facade.
 *
 * Event creation is synchronous and inexpensive; durable Room writes run on the SDK's IO scope so
 * callers never perform database work on the main thread.
 */
internal class TrackLiteManager(
    context: Context,
    private val config: TrackLiteConfig,
    private val repository: EventRepository = createRepository(context),
    analyticsApi: AnalyticsApi = FakeAnalyticsApi(),
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val applicationContext = context.applicationContext
    private val stateLock = Any()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val commandQueue = Channel<suspend () -> Unit>(capacity = Channel.UNLIMITED)
    private val uploadManager = EventUploadManager(
        repository = repository,
        analyticsApi = analyticsApi,
        batchSize = config.batchSize,
    )

    @Volatile
    private var currentUserId: String? = null

    @Volatile
    private var closed: Boolean = false

    init {
        scope.launch {
            for (command in commandQueue) {
                try {
                    command()
                } catch (cancellation: CancellationException) {
                    throw cancellation
                } catch (error: Exception) {
                    debug("SDK command failed", error)
                }
            }
        }
    }

    fun track(eventName: String, properties: Map<String, String>) {
        ensureActive()
        require(eventName.isNotBlank()) { "eventName must not be blank" }

        val event = TrackLiteEvent(
            id = UUID.randomUUID().toString(),
            eventName = eventName,
            timestamp = System.currentTimeMillis(),
            userId = currentUserId,
            properties = properties.toMap(),
        )
        enqueueCommand {
            repository.saveEvent(event)
            debug("Queued ${event.eventName}")
        }
    }

    fun setUserId(userId: String) {
        ensureActive()
        require(userId.isNotBlank()) { "userId must not be blank" }
        synchronized(stateLock) {
            currentUserId = userId
        }
        debug("User identified")
    }

    fun clearUser() {
        ensureActive()
        synchronized(stateLock) {
            currentUserId = null
        }
        debug("User cleared")
    }

    fun flush() {
        ensureActive()
        enqueueCommand {
            val summary = uploadManager.uploadPendingEvents()
            debug(
                "Flush completed: ${summary.sentCount} sent, " +
                    "${summary.failedCount} failed in ${summary.batchCount} batches",
            )
        }
    }

    fun shutdown() {
        synchronized(stateLock) {
            if (closed) return
            closed = true
            currentUserId = null
        }
        commandQueue.close()
        scope.cancel()
        debug("SDK shut down")
    }

    private fun ensureActive() {
        check(!closed) { "TrackLite has been shut down" }
    }

    private fun enqueueCommand(command: suspend () -> Unit) {
        check(commandQueue.trySend(command).isSuccess) {
            "TrackLite is not accepting new commands"
        }
    }

    private fun debug(message: String, throwable: Throwable? = null) {
        if (config.debugMode) {
            val taggedMessage = "${applicationContext.packageName}: $message"
            if (throwable == null) {
                Log.d(LOG_TAG, taggedMessage)
            } else {
                Log.e(LOG_TAG, taggedMessage, throwable)
            }
        }
    }

    private companion object {
        const val LOG_TAG = "TrackLite"

        fun createRepository(context: Context): EventRepository {
            val eventDao = TrackLiteDatabaseProvider.get(context).eventDao()
            return DefaultEventRepository(
                eventQueue = RoomEventQueue(eventDao),
                eventMapper = EventMapper(),
            )
        }
    }
}
