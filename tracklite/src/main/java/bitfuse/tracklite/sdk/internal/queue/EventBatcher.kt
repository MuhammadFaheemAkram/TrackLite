package bitfuse.tracklite.sdk.internal.queue

internal class EventBatcher(
    private val batchSize: Int,
) {
    init {
        require(batchSize > 0) { "batchSize must be greater than zero" }
    }

    fun <T> batch(items: List<T>): List<List<T>> = items.chunked(batchSize)
}
