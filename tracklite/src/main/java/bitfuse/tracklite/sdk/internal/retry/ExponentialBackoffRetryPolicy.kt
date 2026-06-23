package bitfuse.tracklite.sdk.internal.retry

import java.util.concurrent.TimeUnit

internal class ExponentialBackoffRetryPolicy(
    val maxRetryCount: Int,
    private val initialDelayMillis: Long = DEFAULT_INITIAL_DELAY_MILLIS,
    private val maxDelayMillis: Long = Long.MAX_VALUE,
) {
    init {
        require(maxRetryCount > 0) { "maxRetryCount must be greater than zero" }
        require(initialDelayMillis > 0) { "initialDelayMillis must be greater than zero" }
        require(maxDelayMillis >= initialDelayMillis) {
            "maxDelayMillis must be at least initialDelayMillis"
        }
    }

    fun shouldRetry(retryCount: Int): Boolean {
        require(retryCount >= 0) { "retryCount must not be negative" }
        return retryCount < maxRetryCount
    }

    fun delayMillisForAttempt(attempt: Int): Long {
        require(attempt in 1..maxRetryCount) {
            "attempt must be between 1 and maxRetryCount"
        }

        var delay = initialDelayMillis
        repeat(attempt - 1) {
            delay = if (delay > maxDelayMillis / 2) maxDelayMillis else delay * 2
        }
        return delay.coerceAtMost(maxDelayMillis)
    }

    internal companion object {
        val DEFAULT_INITIAL_DELAY_MILLIS: Long = TimeUnit.MINUTES.toMillis(1)
    }
}
