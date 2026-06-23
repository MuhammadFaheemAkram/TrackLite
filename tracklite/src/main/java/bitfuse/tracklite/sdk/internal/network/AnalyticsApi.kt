package bitfuse.tracklite.sdk.internal.network

internal interface AnalyticsApi {
    suspend fun uploadEvents(events: List<EventDto>): UploadResponse
}
