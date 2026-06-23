package bitfuse.tracklite.sdk.internal.database

internal data class EventStatisticsEntity(
    val totalCount: Long,
    val pendingCount: Long,
    val sendingCount: Long,
    val sentCount: Long,
    val failedCount: Long,
)
