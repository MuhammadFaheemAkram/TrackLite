package bitfuse.tracklite.sdk.internal

import android.content.Context
import android.util.Log
import bitfuse.tracklite.sdk.internal.database.TrackLiteDatabaseProvider
import bitfuse.tracklite.sdk.internal.mapper.EventMapper
import bitfuse.tracklite.sdk.internal.network.ConnectivityNetworkMonitor
import bitfuse.tracklite.sdk.internal.network.NetworkMonitor
import bitfuse.tracklite.sdk.internal.queue.RoomEventQueue
import bitfuse.tracklite.sdk.internal.repository.DefaultEventRepository
import bitfuse.tracklite.sdk.internal.repository.EventRepository
import bitfuse.tracklite.sdk.internal.repository.EventStatistics
import bitfuse.tracklite.sdk.internal.util.TrackLiteStateStore
import bitfuse.tracklite.sdk.internal.util.TrackLiteStateStoreProvider
import bitfuse.tracklite.sdk.internal.worker.UploadScheduler
import bitfuse.tracklite.sdk.model.TrackLiteConfig
import bitfuse.tracklite.sdk.model.TrackLiteDebugState
import bitfuse.tracklite.sdk.model.TrackLiteEvent
import java.util.UUID
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.stateIn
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
    private val uploadScheduler: UploadScheduler = UploadScheduler(context),
    networkMonitor: NetworkMonitor = ConnectivityNetworkMonitor(context),
    stateStore: TrackLiteStateStore = TrackLiteStateStoreProvider.get(context),
    dispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    private val applicationContext = context.applicationContext
    private val stateLock = Any()
    private val scope = CoroutineScope(SupervisorJob() + dispatcher)
    private val commandQueue = Channel<suspend () -> Unit>(capacity = Channel.UNLIMITED)
    private val currentUserState = MutableStateFlow<String?>(null)
    private val onlineState = networkMonitor.isOnline
        .distinctUntilChanged()
        .stateIn(scope, SharingStarted.Eagerly, false)

    val debugState: StateFlow<TrackLiteDebugState> = combine(
        repository.observeStatistics(),
        currentUserState,
        stateStore.lastUploadTimeMillis,
        onlineState,
    ) { statistics, currentUserId, lastUploadTimeMillis, isOnline ->
        statistics.toDebugState(
            currentUserId = currentUserId,
            lastUploadTimeMillis = lastUploadTimeMillis,
            isOnline = isOnline,
        )
    }.stateIn(
        scope = scope,
        started = SharingStarted.Eagerly,
        initialValue = EventStatistics.EMPTY.toDebugState(
            currentUserId = null,
            lastUploadTimeMillis = stateStore.lastUploadTimeMillis.value,
            isOnline = false,
        ),
    )

    @Volatile
    private var closed: Boolean = false

    init {
        uploadScheduler.schedulePeriodic(config)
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
        scope.launch {
            onlineState
                .filter { it }
                .collect {
                    uploadScheduler.enqueueImmediate(config)
                    debug("Online; upload scheduled")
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
            userId = currentUserState.value,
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
        currentUserState.value = userId
        debug("User identified")
    }

    fun clearUser() {
        ensureActive()
        currentUserState.value = null
        debug("User cleared")
    }

    fun flush() {
        ensureActive()
        enqueueCommand {
            uploadScheduler.enqueueImmediate(config)
            debug("Immediate flush scheduled")
        }
    }

    fun shutdown() {
        synchronized(stateLock) {
            if (closed) return
            closed = true
            currentUserState.value = null
        }
        commandQueue.close()
        scope.cancel()
        uploadScheduler.cancelAll()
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

    private fun EventStatistics.toDebugState(
        currentUserId: String?,
        lastUploadTimeMillis: Long?,
        isOnline: Boolean,
    ) = TrackLiteDebugState(
        totalEvents = totalCount,
        pendingEvents = pendingCount,
        sendingEvents = sendingCount,
        sentEvents = sentCount,
        failedEvents = failedCount,
        currentUserId = currentUserId,
        lastUploadTimeMillis = lastUploadTimeMillis,
        isOnline = isOnline,
        isInitialized = true,
    )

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
