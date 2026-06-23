package bitfuse.tracklite.sdk.model

/** Read-only diagnostics intended for development dashboards and SDK verification. */
public data class TrackLiteDebugState(
    val totalEvents: Long = 0,
    val pendingEvents: Long = 0,
    val sendingEvents: Long = 0,
    val sentEvents: Long = 0,
    val failedEvents: Long = 0,
    val currentUserId: String? = null,
    val lastUploadTimeMillis: Long? = null,
    val isOnline: Boolean = false,
    val isInitialized: Boolean = false,
)
