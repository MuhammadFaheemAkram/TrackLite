package dev.tracklite.sdk.internal.mapper

import dev.tracklite.sdk.internal.database.EventEntity
import dev.tracklite.sdk.internal.database.EventStatus
import dev.tracklite.sdk.internal.queue.QueuedEvent
import dev.tracklite.sdk.model.TrackLiteEvent

internal class EventMapper(
    private val payloadCodec: EventPayloadCodec = JsonEventPayloadCodec,
) {
    fun toEntity(event: TrackLiteEvent): EventEntity = EventEntity(
        id = event.id,
        eventName = event.eventName,
        timestamp = event.timestamp,
        userId = event.userId,
        payload = payloadCodec.encode(event.properties),
        status = EventStatus.PENDING,
        retryCount = 0,
    )

    fun toQueuedEvent(entity: EventEntity): QueuedEvent = QueuedEvent(
        event = TrackLiteEvent(
            id = entity.id,
            eventName = entity.eventName,
            timestamp = entity.timestamp,
            userId = entity.userId,
            properties = payloadCodec.decode(entity.payload),
        ),
        status = entity.status,
        retryCount = entity.retryCount,
    )
}
