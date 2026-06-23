package bitfuse.tracklite.sdk.internal.repository

internal data class EventStatistics(
    val totalCount: Long,
    val pendingCount: Long,
    val sendingCount: Long,
    val sentCount: Long,
    val failedCount: Long,
) {
    internal companion object {
        val EMPTY = EventStatistics(0, 0, 0, 0, 0)
    }
}
