package bitfuse.tracklite.sdk.internal.queue

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class EventBatcherTest {
    @Test
    fun `one hundred events with size twenty creates five batches`() {
        val events = (1..100).toList()

        val batches = EventBatcher(batchSize = 20).batch(events)

        assertEquals(5, batches.size)
        assertEquals(listOf(20, 20, 20, 20, 20), batches.map(List<Int>::size))
        assertEquals(events, batches.flatten())
    }

    @Test
    fun `final batch contains remainder without padding`() {
        val batches = EventBatcher(batchSize = 3).batch((1..8).toList())

        assertEquals(listOf(3, 3, 2), batches.map(List<Int>::size))
    }

    @Test
    fun `empty input creates no requests`() {
        assertEquals(emptyList<List<Int>>(), EventBatcher(20).batch<Int>(emptyList()))
    }

    @Test
    fun `non-positive batch size is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            EventBatcher(0)
        }
    }
}
