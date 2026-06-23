package bitfuse.tracklite.sdk.internal.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

internal class FakeNetworkMonitor(initiallyOnline: Boolean) : NetworkMonitor {
    private val onlineState = MutableStateFlow(initiallyOnline)

    override val isOnline: StateFlow<Boolean> = onlineState

    fun setOnline(isOnline: Boolean) {
        onlineState.value = isOnline
    }
}
