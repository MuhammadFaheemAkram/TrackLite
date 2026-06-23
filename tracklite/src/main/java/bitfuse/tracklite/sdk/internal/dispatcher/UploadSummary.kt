package bitfuse.tracklite.sdk.internal.dispatcher

internal data class UploadSummary(
    val attemptedCount: Int,
    val sentCount: Int,
    val failedCount: Int,
    val batchCount: Int,
) {
    val isSuccessful: Boolean
        get() = failedCount == 0
}
