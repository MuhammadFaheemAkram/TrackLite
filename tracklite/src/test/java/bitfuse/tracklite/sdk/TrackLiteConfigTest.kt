package bitfuse.tracklite.sdk

import bitfuse.tracklite.sdk.model.TrackLiteConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class TrackLiteConfigTest {
    @Test
    fun `defaults are production friendly`() {
        val config = TrackLiteConfig(apiKey = "demo_key")

        assertEquals(20, config.batchSize)
        assertEquals(15, config.flushIntervalMinutes)
        assertEquals(4, config.maxRetryCount)
        assertEquals(false, config.debugMode)
    }

    @Test
    fun `blank api key is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            TrackLiteConfig(apiKey = " ")
        }
    }

    @Test
    fun `periodic interval below WorkManager minimum is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            TrackLiteConfig(apiKey = "key", flushIntervalMinutes = 14)
        }
    }

    @Test
    fun `non-positive retry limit is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            TrackLiteConfig(apiKey = "key", maxRetryCount = 0)
        }
    }
}
