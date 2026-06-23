package bitfuse.tracklite.sdk.model

/** Configuration used to initialize the TrackLite SDK. */
public data class TrackLiteConfig(
    val apiKey: String,
    val batchSize: Int = 20,
    val flushIntervalMinutes: Long = 15,
    val maxRetryCount: Int = 4,
    val debugMode: Boolean = false,
) {
    init {
        require(apiKey.isNotBlank()) { "apiKey must not be blank" }
        require(batchSize > 0) { "batchSize must be greater than zero" }
        require(flushIntervalMinutes >= 15) {
            "flushIntervalMinutes must be at least 15 for WorkManager periodic work"
        }
        require(maxRetryCount > 0) { "maxRetryCount must be greater than zero" }
    }
}
