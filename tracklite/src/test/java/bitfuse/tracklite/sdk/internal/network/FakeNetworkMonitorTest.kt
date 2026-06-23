package bitfuse.tracklite.sdk.internal.network

import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FakeNetworkMonitorTest {
    @Test
    fun `network state changes emit through flow`() = runTest {
        val monitor = FakeNetworkMonitor(initiallyOnline = false)

        monitor.isOnline.test {
            assertFalse(awaitItem())
            monitor.setOnline(true)
            assertTrue(awaitItem())
            monitor.setOnline(false)
            assertFalse(awaitItem())
            cancelAndIgnoreRemainingEvents()
        }
    }
}
