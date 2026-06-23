package bitfuse.tracklite.sdk.internal.mapper

import bitfuse.tracklite.sdk.internal.database.EventEntity
import bitfuse.tracklite.sdk.internal.database.EventStatus
import bitfuse.tracklite.sdk.model.TrackLiteEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class EventMapperTest {
    private val mapper = EventMapper()

    @Test
    fun `new event maps to pending entity with json payload`() {
        val event = TrackLiteEvent(
            id = "event-1",
            eventName = "purchase",
            timestamp = 123L,
            userId = "user-7",
            properties = mapOf(
                "currency" to "USD",
                "description" to "A \"small\" plan",
            ),
        )

        val entity = mapper.toEntity(event)

        assertEquals("event-1", entity.id)
        assertEquals(EventStatus.PENDING, entity.status)
        assertEquals(0, entity.retryCount)
        assertEquals(event.properties, JsonEventPayloadCodec.decode(entity.payload))
    }

    @Test
    fun `stored entity maps back without losing delivery metadata`() {
        val entity = EventEntity(
            id = "event-2",
            eventName = "screen_opened",
            timestamp = 456L,
            userId = null,
            payload = JsonEventPayloadCodec.encode(mapOf("screen" to "Home")),
            status = EventStatus.FAILED,
            retryCount = 2,
        )

        val queuedEvent = mapper.toQueuedEvent(entity)

        assertEquals("event-2", queuedEvent.event.id)
        assertEquals(mapOf("screen" to "Home"), queuedEvent.event.properties)
        assertEquals(EventStatus.FAILED, queuedEvent.status)
        assertEquals(2, queuedEvent.retryCount)
    }
}
