package bitfuse.tracklite.sdk.internal.retry

import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ExponentialBackoffRetryPolicyTest {
    private val policy = ExponentialBackoffRetryPolicy(maxRetryCount = 4)

    @Test
    fun `attempt delays follow one two four eight minute progression`() {
        val delays = (1..4).map(policy::delayMillisForAttempt)

        assertEquals(
            listOf(1L, 2L, 4L, 8L).map(TimeUnit.MINUTES::toMillis),
            delays,
        )
    }

    @Test
    fun `retry stops when configured limit is reached`() {
        assertTrue(policy.shouldRetry(retryCount = 0))
        assertTrue(policy.shouldRetry(retryCount = 3))
        assertFalse(policy.shouldRetry(retryCount = 4))
    }

    @Test
    fun `delay is capped without overflowing`() {
        val capped = ExponentialBackoffRetryPolicy(
            maxRetryCount = 10,
            initialDelayMillis = 1_000L,
            maxDelayMillis = 4_000L,
        )

        assertEquals(4_000L, capped.delayMillisForAttempt(10))
    }

    @Test
    fun `invalid attempt is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            policy.delayMillisForAttempt(5)
        }
    }
}
