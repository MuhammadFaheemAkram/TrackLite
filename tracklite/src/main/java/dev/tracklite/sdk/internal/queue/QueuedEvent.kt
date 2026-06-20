package dev.tracklite.sdk.internal.queue

import dev.tracklite.sdk.internal.database.EventStatus
import dev.tracklite.sdk.model.TrackLiteEvent

internal data class QueuedEvent(
    val event: TrackLiteEvent,
    val status: EventStatus,
    val retryCount: Int,
)
