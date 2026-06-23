package bitfuse.tracklite.sdk.internal.util

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal interface TrackLiteStateStore {
    val lastUploadTimeMillis: StateFlow<Long?>

    fun recordUpload(timestampMillis: Long)
}

internal class SharedPreferencesTrackLiteStateStore(context: Context) : TrackLiteStateStore {
    private val preferences = context.applicationContext.getSharedPreferences(
        PREFERENCES_NAME,
        Context.MODE_PRIVATE,
    )
    private val lastUploadState = MutableStateFlow(
        if (preferences.contains(KEY_LAST_UPLOAD_TIME)) {
            preferences.getLong(KEY_LAST_UPLOAD_TIME, 0L)
        } else {
            null
        },
    )

    override val lastUploadTimeMillis: StateFlow<Long?> = lastUploadState

    override fun recordUpload(timestampMillis: Long) {
        require(timestampMillis >= 0) { "timestampMillis must not be negative" }
        preferences.edit().putLong(KEY_LAST_UPLOAD_TIME, timestampMillis).apply()
        lastUploadState.value = timestampMillis
    }

    internal companion object {
        const val PREFERENCES_NAME = "tracklite.sdk.state"
        const val KEY_LAST_UPLOAD_TIME = "last_upload_time"
    }
}

internal object TrackLiteStateStoreProvider {
    @Volatile
    private var instance: TrackLiteStateStore? = null

    fun get(context: Context): TrackLiteStateStore =
        instance ?: synchronized(this) {
            instance ?: SharedPreferencesTrackLiteStateStore(context).also { instance = it }
        }

    @Synchronized
    fun resetForTests(context: Context, clearPreferences: Boolean = true) {
        instance = null
        if (clearPreferences) {
            context.applicationContext
                .getSharedPreferences(
                    SharedPreferencesTrackLiteStateStore.PREFERENCES_NAME,
                    Context.MODE_PRIVATE,
                )
                .edit()
                .clear()
                .apply()
        }
    }
}
