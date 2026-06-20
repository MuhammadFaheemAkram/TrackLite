package dev.tracklite.sdk.internal.mapper

import dev.tracklite.sdk.internal.network.EventDto
import dev.tracklite.sdk.model.TrackLiteEvent

internal class EventDtoMapper {
    fun toDto(event: TrackLiteEvent): EventDto = EventDto(
        id = event.id,
        name = event.eventName,
        timestamp = event.timestamp,
        userId = event.userId,
        properties = event.properties,
    )
}
