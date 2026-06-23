package bitfuse.tracklite.sdk.internal.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters

@Database(
    entities = [EventEntity::class],
    version = 1,
    exportSchema = true,
)
@TypeConverters(EventConverters::class)
internal abstract class TrackLiteDatabase : RoomDatabase() {
    abstract fun eventDao(): EventDao
}

internal object TrackLiteDatabaseProvider {
    private const val DATABASE_NAME = "tracklite.db"

    @Volatile
    private var instance: TrackLiteDatabase? = null

    fun get(context: Context): TrackLiteDatabase =
        instance ?: synchronized(this) {
            instance ?: Room.databaseBuilder(
                context.applicationContext,
                TrackLiteDatabase::class.java,
                DATABASE_NAME,
            ).build().also { instance = it }
        }

    @Synchronized
    internal fun resetForTests() {
        instance?.close()
        instance = null
    }
}
