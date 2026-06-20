# TrackLite

TrackLite is a production-inspired Android analytics SDK built as a learning-focused, reusable
library. It explores the design choices behind tools such as Firebase Analytics, Mixpanel,
Amplitude, and PostHog without depending on a real analytics backend.

> **Project status:** Phase 4 — reliable background delivery. WorkManager owns immediate and
> periodic uploads with network constraints, bounded retries, and exponential backoff.

## Why TrackLite exists

Analytics SDKs are compact systems with interesting constraints: their API must be effortless for
host apps, events must survive process death and unreliable networks, background work must respect
Android limits, and implementation details must remain private. TrackLite makes those decisions
visible in a focused portfolio project.

## Current features

- Independent Android library module with a minimal public API
- Validated SDK configuration and public event model
- Internal manager hidden behind a process-wide facade
- Compose sample app that consumes the library through a Gradle project dependency
- Placeholder analytics dashboard and demo event action
- Room-backed event queue with exported versioned schema
- JSON property payloads and explicit delivery status
- Ordered pending-event reads and observable queue state with `Flow`
- Repository and queue boundaries ready for the upload pipeline
- Configurable event batching (`20` events by default)
- Fake analytics API with artificial latency and configurable failure rate
- DTO mapping isolated from public and persistence models
- Serialized SDK commands so `track()` calls complete before a following `flush()`
- All-or-retry batch acknowledgement with `SENDING`, `SENT`, and `FAILED` transitions
- Immediate one-time uploads triggered by `TrackLite.flush()`
- Unique periodic uploads configured at SDK initialization
- Connected-network WorkManager constraints
- Configurable retry cap with durable per-event retry counts
- Exponential 1 → 2 → 4 → 8 minute retry policy
- JVM tests plus Room instrumentation tests on Android SQLite

## Project structure

```text
TrackLite/
├── tracklite/      # Reusable Android library
├── sample-app/     # Compose integration example
└── docs/           # Architecture and phase learning notes
```

The sample app is a client of `:tracklite`; the library never depends on the sample.

## Installation

During local development, add the library module to an Android app:

```kotlin
dependencies {
    implementation(project(":tracklite"))
}
```

Publication coordinates will be introduced in a future release phase.

## Usage

```kotlin
import dev.tracklite.sdk.TrackLite
import dev.tracklite.sdk.model.TrackLiteConfig

TrackLite.initialize(
    context = applicationContext,
    config = TrackLiteConfig(
        apiKey = "demo_key",
        maxRetryCount = 4,
        debugMode = true,
    ),
)

TrackLite.setUserId("user_123")
TrackLite.track(
    eventName = "screen_opened",
    properties = mapOf("screen" to "Home"),
)
TrackLite.flush()
```

Call `TrackLite.clearUser()` when a user signs out and `TrackLite.shutdown()` when the SDK session
should release its resources. Calls other than `initialize` require an active SDK session.

## Architecture overview

```text
Host application
      ↓
TrackLite public facade
      ↓
Internal TrackLiteManager
      ↓
Repository → Room queue → WorkManager → UploadWorker
     ✅            ✅           ✅             ✅
                                                ↓
                                   Upload manager → fake API
```

Only the facade, configuration, and event model are public. Storage, networking, scheduling, and
delivery will remain implementation details so they can evolve without breaking integrations.

## Event lifecycle

`TrackLite.track()` validates and creates an immutable event, snapshots its user and property
context, and queues a Room insert. The event enters the database as `PENDING`. `TrackLite.flush()`
enqueues unique immediate WorkManager work after earlier SDK commands reach Room. The worker
requeues eligible failures, splits a finite snapshot into configured batches, and records `SENT` or
`FAILED`. Initialization also updates a unique periodic request using `flushIntervalMinutes`.

## Retry and batching strategy

Uploads use the configured `batchSize` (20 by default), so 100 pending events produce five upload
requests. A failed batch increments each event's `retryCount`. While that value is below
`maxRetryCount`, the worker returns `Result.retry()` and WorkManager applies one-minute exponential
backoff: approximately 1, 2, 4, then 8 minutes. Exhausted events remain `FAILED` for diagnosis and
the work returns a terminal failure instead of looping forever. Android may defer exact execution
times because WorkManager cooperates with system scheduling and constraints.

## Sample app

Open the `sample-app` run configuration in Android Studio. Its dashboard confirms SDK
initialization and exposes a **Track demo event** action. Live queue statistics replace the
placeholder values in Phase 5.

## Build and test

```bash
./gradlew :tracklite:testDebugUnitTest :sample-app:testDebugUnitTest
./gradlew :tracklite:assembleDebug :sample-app:assembleDebug
./gradlew :tracklite:connectedDebugAndroidTest
```

## Roadmap

1. ✅ SDK foundation — library, public API, sample shell
2. ✅ Room-backed event queue and repository contracts
3. ✅ Fake server, batching, and upload pipeline
4. ✅ Exponential retry and WorkManager scheduling
5. Network awareness, user tools, statistics, and live dashboard
6. Complete open-source documentation and GitHub Actions CI

See the [Phase 1 Summary](docs/PHASE_1_SUMMARY.md) and
[Phase 2 Summary](docs/PHASE_2_SUMMARY.md), and
[Phase 3 Summary](docs/PHASE_3_SUMMARY.md), and
[Phase 4 Summary](docs/PHASE_4_SUMMARY.md) for learning notes.
