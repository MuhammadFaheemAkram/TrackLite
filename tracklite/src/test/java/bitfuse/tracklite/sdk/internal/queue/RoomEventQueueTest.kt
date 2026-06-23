package bitfuse.tracklite.sdk.internal.queue

import bitfuse.tracklite.sdk.internal.database.EventDao
import io.mockk.coVerify
import io.mockk.mockk
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class RoomEventQueueTest {
    private val dao = mockk<EventDao>(relaxed = true)
    private val queue = RoomEventQueue(dao)

    @Test
    fun `empty status update is a safe no-op`() = runTest {
        assertEquals(0, queue.markSent(emptyList()))
        assertEquals(0, queue.markFailed(emptyList()))

        coVerify(exactly = 0) { dao.updateStatus(any(), any()) }
        coVerify(exactly = 0) { dao.markFailed(any(), any()) }
    }

    @Test
    fun `pending rejects a non-positive limit`() {
        assertThrows(IllegalArgumentException::class.java) {
            runTest { queue.pending(0) }
        }
    }
}
