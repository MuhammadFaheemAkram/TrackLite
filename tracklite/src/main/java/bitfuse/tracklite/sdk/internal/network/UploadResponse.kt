package bitfuse.tracklite.sdk.internal.network

internal data class UploadResponse(
    val isSuccessful: Boolean,
    val acceptedEventIds: List<String>,
    val errorMessage: String? = null,
) {
    companion object {
        fun success(eventIds: List<String>): UploadResponse = UploadResponse(
            isSuccessful = true,
            acceptedEventIds = eventIds,
        )

        fun failure(message: String): UploadResponse = UploadResponse(
            isSuccessful = false,
            acceptedEventIds = emptyList(),
            errorMessage = message,
        )
    }
}
