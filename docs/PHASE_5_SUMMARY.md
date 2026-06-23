# Phase 5 Summary — Dashboard and SDK Tools

## Phase Goal

Make the analytics system observable and interactive without exposing Room, WorkManager, or
network implementation details. Add connectivity awareness, live queue statistics, user state,
persisted upload metadata, and a Compose dashboard that exercises the real SDK integration.

## What Was Implemented

- Added the `NetworkMonitor` abstraction.
- Added `ConnectivityNetworkMonitor` using Android's default network callback and validated
  internet capability.
- Added `FakeNetworkMonitor` backed by `StateFlow` for deterministic tests.
- Added the `ACCESS_NETWORK_STATE` permission to the library manifest.
- Added online-triggered immediate upload scheduling while retaining WorkManager constraints.
- Added a single Room aggregate query for total, pending, sending, sent, and failed counts.
- Added repository and queue statistics flows.
- Added persisted SDK state storage for the last upload timestamp.
- Updated `UploadWorker` to record completed upload attempts.
- Added public read-only `TrackLite.debugState` and `TrackLiteDebugState`.
- Connected user identification and clear-user operations to observable state.
- Ensured each event snapshots the current user at `track()` call time.
- Replaced the sample placeholder with a live, scrollable Compose analytics dashboard.
- Added screen-opened, button-click, purchase, set-user, clear-user, and flush demonstrations.
- Added Flow, statistics, user, connectivity, state persistence, worker, and Compose UI tests.

## SDK Concepts Demonstrated

- **Read-only diagnostics:** one immutable public state model avoids exposing database entities or
  repositories.
- **Reactive state composition:** independent persistence, identity, connectivity, and preference
  flows combine into one dashboard contract.
- **Snapshot semantics:** an event retains the user identity active when `track()` was called even
  if the user changes before the asynchronous Room write.
- **Connectivity abstraction:** production and fake monitors share one contract.
- **Layered safeguards:** network callbacks trigger work promptly, while WorkManager constraints
  still prevent execution without connectivity.
- **Process-resilient metadata:** last-upload time survives SDK recreation through private
  preferences.

## Android Concepts Demonstrated

- `ConnectivityManager.NetworkCallback` and `NetworkCapabilities`.
- `callbackFlow`, `StateFlow`, `combine`, `stateIn`, and `distinctUntilChanged`.
- `awaitClose` for callback cleanup.
- Room aggregate projections exposed as `Flow`.
- SharedPreferences for small process-resilient SDK metadata.
- Compose `collectAsState`, scrollable layouts, previews, and UI tests.
- Library manifest permission merging.

## Event Flow

```text
Room statistics ───────┐
current user StateFlow ├──→ TrackLiteDebugState ──→ Compose dashboard
last upload StateFlow ─┤
network StateFlow ─────┘

offline
  ↓
track() → Room PENDING → WorkManager waits
  ↓ connectivity becomes validated
NetworkMonitor emits true
  ↓
unique immediate upload scheduled
  ↓
UploadWorker → last upload time + Room status updates
  ↓
dashboard updates reactively
```

## Important Files Added

- `tracklite/src/main/java/bitfuse/tracklite/sdk/model/TrackLiteDebugState.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/network/NetworkMonitor.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/network/ConnectivityNetworkMonitor.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/network/FakeNetworkMonitor.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/database/EventStatisticsEntity.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/repository/EventStatistics.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/util/TrackLiteStateStore.kt`
- `tracklite/src/test/java/bitfuse/tracklite/sdk/internal/network/FakeNetworkMonitorTest.kt`
- `tracklite/src/androidTest/java/bitfuse/tracklite/sdk/internal/util/TrackLiteStateStoreTest.kt`
- `sample-app/src/androidTest/java/bitfuse/tracklite/sample/DashboardScreenTest.kt`

## Important Classes Added

- `TrackLiteDebugState` — stable public diagnostics snapshot.
- `NetworkMonitor` — connectivity state contract.
- `ConnectivityNetworkMonitor` — real Android implementation.
- `FakeNetworkMonitor` — mutable deterministic test implementation.
- `EventStatisticsEntity` — Room aggregate query projection.
- `EventStatistics` — storage-independent internal count model.
- `TrackLiteStateStore` — last-upload persistence contract.
- `SharedPreferencesTrackLiteStateStore` — Android-backed state implementation.

## Interview Notes

- A debug dashboard should depend on a deliberately designed read model, not internal DAOs. That
  preserves module boundaries and leaves storage free to evolve.
- `StateFlow` is appropriate for current observable SDK state because new collectors immediately
  receive the latest value.
- `NET_CAPABILITY_INTERNET` alone does not prove usable internet; validated capability avoids
  treating captive or unverified networks as online.
- Connectivity callbacks improve responsiveness but are not a substitute for WorkManager
  constraints because connectivity can change between scheduling and execution.
- Aggregate SQL is more efficient than loading and decoding every event solely to count statuses.
- User identity should be captured when an event is created, not when it is eventually uploaded.
- SharedPreferences is sufficient for one small timestamp; a larger metadata model would justify
  DataStore or a dedicated Room table.

## Learning Checklist

- [x] Abstract Android connectivity behind a Flow contract.
- [x] Provide real and fake network monitor implementations.
- [x] Schedule uploads when connectivity returns.
- [x] Observe queue statistics without exposing Room.
- [x] Compose multiple flows into one immutable debug state.
- [x] Track and clear user identity safely.
- [x] Persist and observe last upload time.
- [x] Render all requested dashboard metrics in Compose.
- [x] Demonstrate screen, click, purchase, user, and flush APIs.
- [x] Test Flow emissions with Turbine.
- [x] Test dashboard state interaction on Android.

## Future Improvements

- Persist user identity when opt-in product requirements call for cross-process identification.
- Add lifecycle-aware Flow collection in the sample via `collectAsStateWithLifecycle`.
- Add event-list drill-down and manual retry controls to the debug dashboard.
- Add a network-monitor instrumentation test with controlled connectivity.
- Add timestamps for individual delivery attempts and server response diagnostics.
- Keep sent-event retention bounded with configurable cleanup.
- Add accessibility semantics and screenshot regression tests for the dashboard.
