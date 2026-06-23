package bitfuse.tracklite.sdk.model

/** Public representation of an analytics event. */
public data class TrackLiteEvent(
    val id: String,
    val eventName: String,
    val timestamp: Long,
    val userId: String?,
    val properties: Map<String, String>,
)
