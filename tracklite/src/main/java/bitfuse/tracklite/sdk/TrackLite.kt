package bitfuse.tracklite.sdk

import android.content.Context
import bitfuse.tracklite.sdk.internal.TrackLiteManager
import bitfuse.tracklite.sdk.model.TrackLiteConfig
import bitfuse.tracklite.sdk.model.TrackLiteDebugState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Stable, process-wide entry point for the TrackLite analytics SDK. */
public object TrackLite {
    private val lock = Any()
    private val uninitializedDebugState = MutableStateFlow(TrackLiteDebugState())

    @Volatile
    private var manager: TrackLiteManager? = null

    /** Live read-only diagnostics for development dashboards. */
    @get:JvmStatic
    public val debugState: StateFlow<TrackLiteDebugState>
        get() = manager?.debugState ?: uninitializedDebugState

    /** Initializes TrackLite. Repeated calls replace the previous SDK session. */
    @JvmStatic
    public fun initialize(context: Context, config: TrackLiteConfig) {
        synchronized(lock) {
            manager?.shutdown()
            manager = TrackLiteManager(context.applicationContext, config)
        }
    }

    /** Captures an event for processing by the SDK. */
    @JvmStatic
    @JvmOverloads
    public fun track(
        eventName: String,
        properties: Map<String, String> = emptyMap(),
    ) {
        requireManager().track(eventName, properties)
    }

    /** Requests an immediate upload of queued events. */
    @JvmStatic
    public fun flush() {
        requireManager().flush()
    }

    /** Associates future events with a user. */
    @JvmStatic
    public fun setUserId(userId: String) {
        requireManager().setUserId(userId)
    }

    /** Removes the active user association. */
    @JvmStatic
    public fun clearUser() {
        requireManager().clearUser()
    }

    /** Releases the active SDK session. A later call to [initialize] may start a new one. */
    @JvmStatic
    public fun shutdown() {
        synchronized(lock) {
            manager?.shutdown()
            manager = null
        }
    }

    private fun requireManager(): TrackLiteManager =
        checkNotNull(manager) { "TrackLite.initialize(context, config) must be called first" }
}
