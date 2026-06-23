package bitfuse.tracklite.sdk.internal.queue

import bitfuse.tracklite.sdk.internal.database.EventStatus
import bitfuse.tracklite.sdk.model.TrackLiteEvent

internal data class QueuedEvent(
    val event: TrackLiteEvent,
    val status: EventStatus,
    val retryCount: Int,
)
