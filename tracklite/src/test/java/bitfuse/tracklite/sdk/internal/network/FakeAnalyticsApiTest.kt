package bitfuse.tracklite.sdk.internal.network

import kotlin.random.Random
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class FakeAnalyticsApiTest {
    @Test
    fun `successful response acknowledges every event after artificial delay`() = runTest {
        val api = FakeAnalyticsApi(
            failureRate = 0.0,
            networkDelayMillis = 250L,
            random = Random(1),
        )
        val events = listOf(event("one"), event("two"))

        val response = api.uploadEvents(events)

        assertTrue(response.isSuccessful)
        assertEquals(listOf("one", "two"), response.acceptedEventIds)
        assertEquals(250L, currentTime)
    }

    @Test
    fun `failure response accepts no events`() = runTest {
        val api = FakeAnalyticsApi(
            failureRate = 1.0,
            networkDelayMillis = 0L,
            random = Random(1),
        )

        val response = api.uploadEvents(listOf(event("one")))

        assertFalse(response.isSuccessful)
        assertEquals(emptyList<String>(), response.acceptedEventIds)
        assertTrue(response.errorMessage?.isNotBlank() == true)
    }

    @Test
    fun `invalid failure rate is rejected`() {
        assertThrows(IllegalArgumentException::class.java) {
            FakeAnalyticsApi(failureRate = 1.1)
        }
    }

    private fun event(id: String) = EventDto(
        id = id,
        name = "test_event",
        timestamp = 1L,
        userId = null,
        properties = emptyMap(),
    )
}
