# TrackLite

TrackLite is a production-inspired Android analytics SDK built as a reusable library and learning
reference. It demonstrates the architecture behind event collection tools such as Firebase
Analytics, Mixpanel, Amplitude, and PostHog while using a configurable fake backend.

The project is intentionally split into an independent Android library and a Compose sample app.
Host applications interact with a small public facade; Room, WorkManager, networking, retries, and
diagnostics remain internal.

## Why TrackLite exists

Analytics SDKs are compact reliability systems. Their API must be easy to call from anywhere,
events must survive process death and unreliable networks, background work must respect Android
limits, and implementation details must evolve without breaking host apps. TrackLite makes those
tradeoffs visible in a focused, testable codebase.

## Features

- Minimal process-wide API: initialize, track, flush, identify, clear, and shut down
- Independent Android library module with a Compose integration sample
- Room-backed event queue with exported versioned schema
- Immutable events with JSON properties and user snapshots
- `PENDING`, `SENDING`, `SENT`, and `FAILED` delivery states
- Configurable bounded batching
- Fake analytics API with latency and failure simulation
- Complete-batch acknowledgement and at-least-once retry safety
- WorkManager one-time and periodic uploads with connected-network constraints
- Configurable retry cap and exponential 1 → 2 → 4 → 8 minute backoff
- Recovery for interrupted `SENDING` batches
- Real and fake network monitor implementations
- Live `StateFlow` diagnostics and persisted last-upload metadata
- Compose dashboard for tracking, purchases, users, queue metrics, and flushes
- JVM, Room, worker, Flow, and Compose instrumentation tests
- GitHub Actions build and emulator CI

## Requirements

- Android min SDK 24
- Android compile SDK 36.1
- Java 11-compatible bytecode
- Kotlin/Android host project

## Project structure

```text
TrackLite/
├── tracklite/                  # Reusable Android SDK (AAR)
│   ├── schemas/                # Versioned Room schemas
│   └── src/
├── sample-app/                 # Compose integration and dashboard
├── docs/                       # Design, architecture, testing, and phase notes
└── .github/                    # CI and contribution templates
```

The dependency direction is one-way: `sample-app` depends on `tracklite`; the SDK never depends on
the sample.

## Installation

For source-based integration, include the module and add the dependency:

```kotlin
// settings.gradle.kts
include(":tracklite")
```

```kotlin
// app/build.gradle.kts
dependencies {
    implementation(project(":tracklite"))
}
```

To consume a local AAR, build `:tracklite:assembleRelease` and use the artifact under
`tracklite/build/outputs/aar/`. Maven publication is listed on the roadmap.

## Quick start

Initialize once from `Application.onCreate()` or another process-level entry point:

```kotlin
import bitfuse.tracklite.sdk.TrackLite
import bitfuse.tracklite.sdk.model.TrackLiteConfig

TrackLite.initialize(
    context = applicationContext,
    config = TrackLiteConfig(
        apiKey = "demo_key",
        batchSize = 20,
        flushIntervalMinutes = 15,
        maxRetryCount = 4,
        debugMode = true,
    ),
)
```

Track events with or without properties:

```kotlin
TrackLite.track("button_clicked")

TrackLite.track(
    eventName = "purchase",
    properties = mapOf(
        "price" to "20",
        "currency" to "USD",
    ),
)
```

Associate future events with a user and request a durable immediate upload:

```kotlin
TrackLite.setUserId("user_123")
TrackLite.flush()

TrackLite.clearUser() // Call on sign-out.
TrackLite.shutdown()  // Cancels this SDK session and scheduled TrackLite work.
```

Calls other than `initialize` require an active SDK session. Event names, user IDs, API keys,
batch sizes, periodic intervals, and retry limits are validated early.

## Debug state

Development dashboards can observe SDK state without accessing internal storage:

```kotlin
import bitfuse.tracklite.sdk.TrackLite
import bitfuse.tracklite.sdk.model.TrackLiteDebugState
import kotlinx.coroutines.flow.StateFlow

val state: StateFlow<TrackLiteDebugState> = TrackLite.debugState
```

The state reports total, pending, sending, sent, and failed event counts plus current user,
validated connectivity, initialization status, and last upload time.

## Architecture overview

```text
Host application
      ↓
TrackLite facade
      ↓
TrackLiteManager ───────→ TrackLiteDebugState ───────→ Sample dashboard
      ↓                            ↑
Repository ← statistics Flow ─ Room queue
      ↑                            ↓
UploadWorker ← WorkManager ← immediate / periodic / online trigger
      ↓
EventUploadManager → EventBatcher → AnalyticsApi → FakeAnalyticsApi
```

Only `TrackLite`, `TrackLiteConfig`, `TrackLiteEvent`, and `TrackLiteDebugState` are public. See
[Architecture](docs/ARCHITECTURE.md) and [SDK Design](docs/SDK_DESIGN.md) for detailed boundaries and
decisions.

## Event lifecycle

1. `track()` validates input and snapshots ID, timestamp, user, and properties.
2. A FIFO SDK command queue persists the event to Room as `PENDING` off the main thread.
3. Periodic, manual, or connectivity-triggered WorkManager work waits for network connectivity.
4. The worker recovers interrupted work and requeues eligible failures.
5. Pending events are split into configured batches and marked `SENDING`.
6. Complete server acknowledgement marks the batch `SENT`.
7. Rejection, partial acknowledgement, or transport failure marks the batch `FAILED` and
   increments retry counts.

Events are never deleted merely because an upload failed. See [Event Pipeline](docs/EVENT_PIPELINE.md).

## Batching strategy

`batchSize` defaults to 20. A finite pending snapshot prevents an upload run from growing forever
while producers continue tracking. For example, 100 pending events produce five requests of 20.
The next scheduled run handles events created after the snapshot.

## Retry strategy

Failed events remain durable. While an event's `retryCount` is below `maxRetryCount`, the worker
returns `Result.retry()` and WorkManager applies exponential backoff from a one-minute base:
approximately 1, 2, 4, then 8 minutes. Exhausted events remain `FAILED` for diagnostics, and the
work returns a terminal result instead of hot-looping. Exact execution time is controlled by
Android scheduling and constraints. See [Retry Strategy](docs/RETRY_STRATEGY.md).

## Sample app

Run the `sample-app` configuration in Android Studio. The dashboard demonstrates:

- automatic home-screen tracking;
- button-click and purchase events;
- setting and clearing `user_123`;
- manual flush scheduling;
- total, pending, sending, sent, and failed counts;
- connectivity and last upload time.

The sample is a consumer demonstration, not part of the SDK artifact.

## Build and test

```bash
# Fast verification
./gradlew :tracklite:testDebugUnitTest :sample-app:testDebugUnitTest
./gradlew :tracklite:lintDebug :sample-app:lintDebug
./gradlew :tracklite:assembleDebug :sample-app:assembleDebug

# Requires a running emulator or device
./gradlew :tracklite:connectedDebugAndroidTest :sample-app:connectedDebugAndroidTest
```

See [Testing](docs/TESTING.md) for the test matrix and CI behavior.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [SDK Design](docs/SDK_DESIGN.md)
- [Event Pipeline](docs/EVENT_PIPELINE.md)
- [Retry Strategy](docs/RETRY_STRATEGY.md)
- [Testing](docs/TESTING.md)
- [Roadmap](docs/ROADMAP.md)
- Phase learning summaries: [1](docs/PHASE_1_SUMMARY.md), [2](docs/PHASE_2_SUMMARY.md),
  [3](docs/PHASE_3_SUMMARY.md), [4](docs/PHASE_4_SUMMARY.md),
  [5](docs/PHASE_5_SUMMARY.md), [6](docs/PHASE_6_SUMMARY.md)

## Roadmap

The six showcase phases are complete. Future work includes a real HTTP transport, Maven Central
publication, retention cleanup, server-directed retries, migration fixtures, and richer diagnostics.
See the full [Roadmap](docs/ROADMAP.md).

## Contributing and security

Contributions are welcome. Read [CONTRIBUTING.md](CONTRIBUTING.md) and
[CODE_OF_CONDUCT.md](CODE_OF_CONDUCT.md) before opening a pull request. Report vulnerabilities using
the private process in [SECURITY.md](SECURITY.md).

## License

TrackLite is available under the [MIT License](LICENSE).
