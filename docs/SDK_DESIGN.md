# SDK Design

## Public API

```kotlin
TrackLite.initialize(context, config)
TrackLite.track(eventName, properties)
TrackLite.flush()
TrackLite.setUserId(userId)
TrackLite.clearUser()
TrackLite.shutdown()
TrackLite.debugState
```

The facade favors call-site ergonomics for cross-cutting analytics. All operational methods return
`Unit`; persistence and delivery happen asynchronously. Invalid usage, such as tracking before
initialization or supplying blank identifiers, fails early with a clear exception.

## Public models

### TrackLiteConfig

Configuration groups stable required input and evolving optional behavior:

- `apiKey` identifies an integration;
- `batchSize` bounds backend requests;
- `flushIntervalMinutes` configures periodic work and must be at least 15;
- `maxRetryCount` caps durable attempts;
- `debugMode` enables SDK logging.

### TrackLiteEvent

An event is immutable: ID, name, timestamp, optional user, and string properties. It is distinct
from `EventEntity` and `EventDto`, preventing persistence or backend changes from becoming public
breaking changes.

### TrackLiteDebugState

The read-only state is intended for development tooling. It exposes aggregate diagnostics, not
event payloads or mutation capabilities.

## Lifecycle semantics

- `initialize` stores application context only and replaces a previous SDK session.
- `track`, identity, and flush operations require initialization.
- `setUserId` affects future events; existing events keep their captured user.
- `clearUser` restores anonymous tracking for future events.
- `flush` schedules durable immediate work rather than blocking for completion.
- `shutdown` closes command processing and cancels TrackLite-owned WorkManager jobs.

## Visibility policy

Kotlin `internal` is used for managers, entities, DAOs, DTOs, repositories, queues, workers,
network monitors, codecs, and retry policies. Consumer ProGuard rules are currently empty because
Room and WorkManager ship their own required rules and the public API does not rely on consumer-side
reflection.

## Responsibilities

| Component | Responsibility |
| --- | --- |
| `TrackLite` | Stable integration facade and lifecycle guard |
| `TrackLiteManager` | Composition, command ordering, user/debug state |
| `EventRepository` | Domain persistence and delivery operations |
| `EventQueue` | Entity queue and status transitions |
| `UploadScheduler` | Unique WorkManager request construction |
| `UploadWorker` | Durable process-recreatable orchestration |
| `EventUploadManager` | Batching, API invocation, outcome transitions |
| `NetworkMonitor` | Validated online/offline state |
| `TrackLiteStateStore` | Small persistent SDK metadata |

## Extensibility

### Real HTTP backend

Implement `AnalyticsApi`, map authentication into the transport layer, and inject it through a
worker factory or internal dependency container. The public event API and Room queue need not
change.

### Dependency injection

The current explicit composition keeps the sample readable. Hilt or another DI framework can be
introduced internally around the same constructor boundaries without requiring host apps to use it.

### Publication

Add Maven Publish configuration, artifact coordinates, sources/Javadoc artifacts, signing, and a
release workflow. The sample should continue consuming the project module in repository builds.

### New diagnostics

Extend the internal aggregate and append optional fields to `TrackLiteDebugState` with defaults.
Avoid exposing DAOs or mutable flows.

## Compatibility principles

- Prefer additive configuration defaults.
- Keep persisted schema changes behind tested migrations.
- Preserve event IDs for backend deduplication.
- Do not change delivery guarantees silently.
- Treat public model or behavior changes as semantic-versioning decisions.
