package dev.tracklite.sdk.internal

import android.content.Context
import android.util.Log
import dev.tracklite.sdk.model.TrackLiteConfig
import dev.tracklite.sdk.model.TrackLiteEvent
import java.util.UUID

/**
 * Internal coordinator behind the stable public facade.
 *
 * Phase 1 keeps events in memory only long enough to demonstrate the API boundary. Room-backed
 * persistence replaces this placeholder in Phase 2.
 */
internal class TrackLiteManager(
    context: Context,
    private val config: TrackLiteConfig,
) {
    private val applicationContext = context.applicationContext
    private val stateLock = Any()

    @Volatile
    private var currentUserId: String? = null

    @Volatile
    private var closed: Boolean = false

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
        debug("Captured ${event.eventName}; persistence arrives in Phase 2")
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
        debug("Flush requested; background uploads arrive in Phase 4")
    }

    fun shutdown() {
        synchronized(stateLock) {
            if (closed) return
            closed = true
            currentUserId = null
        }
        debug("SDK shut down")
    }

    private fun ensureActive() {
        check(!closed) { "TrackLite has been shut down" }
    }

    private fun debug(message: String) {
        if (config.debugMode) {
            Log.d(LOG_TAG, "${applicationContext.packageName}: $message")
        }
    }

    private companion object {
        const val LOG_TAG = "TrackLite"
    }
}
