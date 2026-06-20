package dev.tracklite.sdk

import android.content.Context
import dev.tracklite.sdk.internal.TrackLiteManager
import dev.tracklite.sdk.model.TrackLiteConfig

/** Stable, process-wide entry point for the TrackLite analytics SDK. */
public object TrackLite {
    private val lock = Any()

    @Volatile
    private var manager: TrackLiteManager? = null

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
