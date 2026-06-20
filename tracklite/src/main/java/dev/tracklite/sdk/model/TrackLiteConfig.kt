package dev.tracklite.sdk.model

/** Configuration used to initialize the TrackLite SDK. */
public data class TrackLiteConfig(
    val apiKey: String,
    val batchSize: Int = 20,
    val flushIntervalMinutes: Long = 15,
    val debugMode: Boolean = false,
) {
    init {
        require(apiKey.isNotBlank()) { "apiKey must not be blank" }
        require(batchSize > 0) { "batchSize must be greater than zero" }
        require(flushIntervalMinutes > 0) { "flushIntervalMinutes must be greater than zero" }
    }
}
