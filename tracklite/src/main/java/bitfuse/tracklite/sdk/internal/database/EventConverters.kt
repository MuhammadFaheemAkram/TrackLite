package bitfuse.tracklite.sdk.internal.database

import androidx.room.TypeConverter

internal class EventConverters {
    @TypeConverter
    fun fromStatus(status: EventStatus): String = status.name

    @TypeConverter
    fun toStatus(value: String): EventStatus = EventStatus.valueOf(value)
}
