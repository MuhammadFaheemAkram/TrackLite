package bitfuse.tracklite.sdk.internal.network

internal data class EventDto(
    val id: String,
    val name: String,
    val timestamp: Long,
    val userId: String?,
    val properties: Map<String, String>,
)
