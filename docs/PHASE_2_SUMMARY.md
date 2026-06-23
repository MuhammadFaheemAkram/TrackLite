# Phase 2 Summary — Event Storage Layer

## Phase Goal

Make tracked events durable without expanding the public SDK API. Introduce Room as the local
source of truth, isolate persistence behind queue and repository boundaries, and verify behavior on
both the JVM and a real Android SQLite runtime.

## What Was Implemented

- Added Room runtime, compiler, schema export, coroutines, MockK, Turbine, and test dependencies.
- Added the `events` table with every required field and a status/timestamp query index.
- Added ordered pending-event queries, `Flow` observation, status counts, and atomic status updates.
- Added explicit `PENDING`, `SENDING`, `SENT`, and `FAILED` delivery states.
- Added JSON serialization for event property payloads.
- Added an `EventQueue` abstraction backed by `RoomEventQueue`.
- Added an `EventRepository` abstraction backed by `DefaultEventRepository`.
- Wired `TrackLiteManager` to persist new events on a supervised IO coroutine scope.
- Exported and committed the version 1 Room schema for future migration testing.
- Added mapper, queue, repository, Flow, and instrumented DAO tests.

## SDK Concepts Demonstrated

- **Durable queue:** Room, not memory, owns pending analytics work.
- **Repository boundary:** domain behavior does not depend directly on Room APIs.
- **Queue boundary:** upload code can manipulate delivery state without knowing SQL details.
- **Stable public API:** storage was added with no new public integration types or methods.
- **Composition root:** `TrackLiteManager` constructs internal database, queue, mapper, and repository
  dependencies.
- **Failure isolation:** a `SupervisorJob` keeps one failed persistence operation from cancelling
  unrelated SDK work.
- **Schema evolution:** exported schema JSON establishes a baseline for future migrations.

## Android Concepts Demonstrated

- Room entities, DAOs, type converters, database configuration, and generated implementations.
- KSP annotation processing with AGP built-in Kotlin.
- Indexed SQLite queries and deterministic ordering.
- Suspend DAO writes and observable Room `Flow` queries.
- Application-scoped singleton database ownership.
- Coroutine dispatching that keeps disk IO off the main thread.
- In-memory Room instrumentation testing with `AndroidJUnitRunner`.

## Event Flow

```text
TrackLite.track(eventName, properties)
                ↓
        TrackLiteManager
  create ID + timestamp + user snapshot
                ↓
      DefaultEventRepository
                ↓
 EventMapper → JSON payload + PENDING
                ↓
         RoomEventQueue
                ↓
      EventDao → events table
```

Pending rows are returned oldest-first and capped by a caller-provided limit. Phase 3 will consume
that ordered list in upload batches and transition records through delivery states.

## Important Files Added

- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/database/EventEntity.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/database/EventDao.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/database/TrackLiteDatabase.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/queue/EventQueue.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/queue/RoomEventQueue.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/repository/EventRepository.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/repository/DefaultEventRepository.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/mapper/EventMapper.kt`
- `tracklite/schemas/bitfuse.tracklite.sdk.internal.database.TrackLiteDatabase/1.json`
- `tracklite/src/androidTest/java/bitfuse/tracklite/sdk/internal/database/EventDaoTest.kt`

## Important Classes Added

- `EventEntity` — exact persisted representation of an analytics event.
- `EventStatus` — delivery state machine values.
- `EventDao` — SQL-backed queue operations and observable queries.
- `TrackLiteDatabase` — Room database definition.
- `EventQueue` and `RoomEventQueue` — storage-specific queue boundary and implementation.
- `EventRepository` and `DefaultEventRepository` — domain-facing persistence boundary.
- `EventMapper` — translation between SDK event and persistence models.
- `QueuedEvent` — internal event plus delivery metadata.

## Interview Notes

- Room is useful in an SDK because it provides transactions, compile-time query checks, observable
  state, and migration tooling without exposing database concerns to host apps.
- A repository and a queue are not redundant here: the repository speaks in domain events, while
  the queue owns persistence models and delivery transitions.
- A composite index on `(status, timestamp)` matches the uploader's primary access pattern:
  finding the oldest events in one state.
- Persisting enum names through a converter is more diagnosable and stable than relying on enum
  ordinals.
- Exported schemas should be version-controlled; otherwise Room migration tests cannot validate
  upgrades from real historical structures.
- SDK disk operations must never block the host application's main thread.

## Learning Checklist

- [x] Define a Room entity with a primary key and composite index.
- [x] Create suspend DAO writes and bounded ordered reads.
- [x] Observe database invalidation through `Flow`.
- [x] Persist delivery state with a type converter.
- [x] Separate database, queue, repository, mapper, and domain responsibilities.
- [x] Serialize arbitrary string properties into a payload column.
- [x] Export a versioned Room schema.
- [x] Unit-test mapping and repository behavior with MockK and Turbine.
- [x] Test Room CRUD and status transitions on an Android emulator.

## Future Improvements

- Add explicit Room migrations when the schema changes.
- Add a fake analytics server and DTO mapping.
- Claim pending events as `SENDING` in transactional batches.
- Mark confirmed batches `SENT` and failed batches `FAILED`.
- Recover stale `SENDING` events after interruption.
- Add bounded exponential retry metadata and scheduling.
- Expose internal queue statistics to the sample dashboard without widening the SDK API.
