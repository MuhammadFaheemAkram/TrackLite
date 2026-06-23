package bitfuse.tracklite.sdk.internal.mapper

import bitfuse.tracklite.sdk.model.TrackLiteEvent
import org.junit.Assert.assertEquals
import org.junit.Test

class EventDtoMapperTest {
    @Test
    fun `event maps to backend contract without losing fields`() {
        val event = TrackLiteEvent(
            id = "event-1",
            eventName = "purchase",
            timestamp = 123L,
            userId = "user-7",
            properties = mapOf("currency" to "USD"),
        )

        val dto = EventDtoMapper().toDto(event)

        assertEquals(event.id, dto.id)
        assertEquals(event.eventName, dto.name)
        assertEquals(event.timestamp, dto.timestamp)
        assertEquals(event.userId, dto.userId)
        assertEquals(event.properties, dto.properties)
    }
}
