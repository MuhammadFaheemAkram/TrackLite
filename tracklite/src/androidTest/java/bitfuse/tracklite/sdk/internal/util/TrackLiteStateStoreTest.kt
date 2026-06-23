package bitfuse.tracklite.sdk.internal.util

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import app.cash.turbine.test
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class TrackLiteStateStoreTest {
    private lateinit var context: Context

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        TrackLiteStateStoreProvider.resetForTests(context)
    }

    @After
    fun tearDown() {
        TrackLiteStateStoreProvider.resetForTests(context)
    }

    @Test
    fun uploadTimeEmitsAndSurvivesStoreRecreation() = runTest {
        val store = TrackLiteStateStoreProvider.get(context)
        store.lastUploadTimeMillis.test {
            assertEquals(null, awaitItem())
            store.recordUpload(123L)
            assertEquals(123L, awaitItem())
            cancelAndIgnoreRemainingEvents()
        }

        TrackLiteStateStoreProvider.resetForTests(context, clearPreferences = false)

        assertEquals(123L, TrackLiteStateStoreProvider.get(context).lastUploadTimeMillis.value)
    }
}
