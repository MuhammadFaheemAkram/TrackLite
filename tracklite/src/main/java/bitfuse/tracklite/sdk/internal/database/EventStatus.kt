package bitfuse.tracklite.sdk.internal.database

/** Delivery state persisted with every queued event. */
internal enum class EventStatus {
    PENDING,
    SENDING,
    SENT,
    FAILED,
}
