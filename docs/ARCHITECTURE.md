# TrackLite Architecture

## Goals

TrackLite is designed around four constraints:

1. Host integration must remain small and stable.
2. Tracking must never perform disk or network work on the caller's thread.
3. Events must remain recoverable across failures and process death.
4. Internal storage, transport, and scheduling must be replaceable without public API changes.

## Module boundary

```text
sample-app ─────────→ tracklite
Compose client         Android library/AAR
```

The SDK contains no activity, launcher, or dependency on the sample. Its manifest contributes only
the connectivity permission and transitive WorkManager initialization components.

## Layered design

```text
Public API
  TrackLite, TrackLiteConfig, TrackLiteEvent, TrackLiteDebugState
        ↓
Coordination
  TrackLiteManager, FIFO command channel, reactive debug state
        ↓
Domain boundaries
  EventRepository, EventQueue, NetworkMonitor, TrackLiteStateStore
        ↓
Infrastructure
  Room, ConnectivityManager, SharedPreferences, WorkManager
        ↓
Delivery
  UploadWorker → EventUploadManager → EventBatcher → AnalyticsApi
```

### Public API

`TrackLite` is a process-wide facade. It owns one internal manager and provides lifecycle,
tracking, identity, flush, and diagnostics operations. Public models are immutable. No DAO, worker,
entity, DTO, or backend type crosses this boundary.

### TrackLiteManager

The manager is the process composition root. It creates internal dependencies, owns user state,
combines diagnostic flows, schedules background work, and serializes `track()` and `flush()` through
one channel consumer. FIFO command processing means a flush requested after an event cannot be
scheduled before that event reaches Room.

### Repository and queue

`EventRepository` speaks in SDK events and statistics. `EventQueue` speaks in persistence entities
and delivery transitions. This split keeps mapping and domain behavior out of the DAO while keeping
SQL-specific concerns out of the upload pipeline.

### Room

Room is the source of truth. The `events` table stores immutable event data plus mutable delivery
metadata. A composite `(status, timestamp)` index supports the uploader's oldest-pending query.
The schema is exported and version-controlled for future migration validation.

### WorkManager

`UploadScheduler` creates unique immediate and periodic requests. Both require connected network
and use exponential backoff. `UploadWorker` reconstructs dependencies from application context and
immutable input data, which allows Android to execute it without a live SDK singleton.

### Delivery pipeline

`EventUploadManager` processes a finite snapshot, partitions it through `EventBatcher`, transitions
batches to `SENDING`, maps events into `EventDto`, and invokes `AnalyticsApi`. The fake API can be
replaced without changing batching, persistence, or the public API.

### Observability

Room aggregate statistics, user `StateFlow`, network state, and persisted upload time combine into
`TrackLiteDebugState`. The sample observes this read model instead of accessing internals.

## Concurrency model

- Public `track()` is non-blocking and creates an immutable snapshot.
- One unbounded channel preserves SDK command order.
- A `SupervisorJob` isolates independent manager tasks.
- One manager mutex prevents overlapping in-process batch uploads.
- One worker mutex serializes immediate and periodic workers in the default process.
- Room remains authoritative across cancellation or process recreation.

## Failure model

- Validation errors fail immediately at the API boundary.
- Persistence errors are isolated and logged in debug mode.
- Rejections, partial acknowledgements, and transport exceptions retain events as `FAILED`.
- Worker startup recovers stale `SENDING` records to `PENDING`.
- Retry caps prevent poison events from running indefinitely.
- Exhausted rows remain available to diagnostics.

## Dependency direction

Infrastructure implementations depend inward on contracts. The public facade depends on the
manager, but consumers never construct or reference the internal graph. This supports future HTTP,
database, scheduler, or dependency-injection changes with minimal compatibility risk.
