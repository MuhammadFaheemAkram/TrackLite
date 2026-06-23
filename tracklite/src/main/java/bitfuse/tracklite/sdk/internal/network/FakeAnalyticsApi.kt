package bitfuse.tracklite.sdk.internal.network

import kotlin.random.Random
import kotlinx.coroutines.delay

internal class FakeAnalyticsApi(
    private val failureRate: Double = DEFAULT_FAILURE_RATE,
    private val networkDelayMillis: Long = DEFAULT_NETWORK_DELAY_MILLIS,
    private val random: Random = Random.Default,
) : AnalyticsApi {
    init {
        require(failureRate in 0.0..1.0) { "failureRate must be between 0.0 and 1.0" }
        require(networkDelayMillis >= 0) { "networkDelayMillis must not be negative" }
    }

    override suspend fun uploadEvents(events: List<EventDto>): UploadResponse {
        delay(networkDelayMillis)

        return if (random.nextDouble() < failureRate) {
            UploadResponse.failure("Fake analytics server rejected the batch")
        } else {
            UploadResponse.success(events.map(EventDto::id))
        }
    }

    private companion object {
        const val DEFAULT_FAILURE_RATE = 0.1
        const val DEFAULT_NETWORK_DELAY_MILLIS = 500L
    }
}
