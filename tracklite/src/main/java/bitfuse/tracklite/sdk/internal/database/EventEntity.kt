package bitfuse.tracklite.sdk.internal.database

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "events",
    indices = [Index(value = ["status", "timestamp"])],
)
internal data class EventEntity(
    @PrimaryKey val id: String,
    val eventName: String,
    val timestamp: Long,
    val userId: String?,
    val payload: String,
    val status: EventStatus,
    val retryCount: Int,
)
