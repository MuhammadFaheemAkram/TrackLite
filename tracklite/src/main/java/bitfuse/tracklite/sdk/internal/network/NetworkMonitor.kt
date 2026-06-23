package bitfuse.tracklite.sdk.internal.network

import kotlinx.coroutines.flow.Flow

internal interface NetworkMonitor {
    val isOnline: Flow<Boolean>
}
