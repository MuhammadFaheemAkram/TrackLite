# Event Pipeline

## Overview

```text
track()
  ↓
validate + snapshot event
  ↓
FIFO SDK command queue
  ↓
Room insert (PENDING)
  ↓
WorkManager trigger
  ├── periodic interval
  ├── manual flush
  └── connectivity regained
  ↓
UploadWorker
  ↓
recover SENDING + requeue eligible FAILED
  ↓
finite pending snapshot
  ↓
batch → SENDING → DTO → AnalyticsApi
  ├── complete acknowledgement → SENT
  └── reject / partial / exception → FAILED
```

## 1. Event creation

`TrackLite.track()` requires a non-blank event name. The manager immediately generates a UUID,
captures the timestamp and current user, and copies the property map. Copying creates snapshot
semantics even if the caller later mutates its map or clears the user.

## 2. Local queue

The event is encoded into an `EventEntity` and inserted as `PENDING`. Properties are stored as JSON.
Room is the source of truth; the in-memory channel orders commands but is not the durable queue.

## 3. Scheduling

Periodic work is registered during initialization. `flush()` schedules unique immediate work after
earlier channel commands complete. A transition to validated connectivity also schedules immediate
work. Every request retains a connected-network constraint.

## 4. Worker recovery

Before reading pending events, the worker:

1. moves stale `SENDING` rows back to `PENDING`;
2. moves `FAILED` rows below the retry cap back to `PENDING`.

This makes interrupted and transiently failed work eligible without touching exhausted failures.

## 5. Snapshot and batching

The upload manager reads a finite ordered snapshot. `EventBatcher` preserves order and creates
chunks no larger than `batchSize`. Events tracked during this run stay pending for a future run.

## 6. Delivery transition

Each batch is marked `SENDING` before API work. `EventDtoMapper` separates the backend contract from
public and persistence models. `AnalyticsApi` returns acknowledged IDs.

TrackLite marks a batch `SENT` only when the response is successful and contains every requested
ID. This prevents unacknowledged events from disappearing.

## 7. Failure behavior

Server rejection, partial acknowledgement, or a thrown transport exception marks the complete
batch `FAILED` and increments retry counts. Retrying a partially accepted batch may create
duplicates, so a production backend should deduplicate with event IDs. This is intentional
at-least-once delivery: duplicates are preferable to silent loss.

## 8. Observability

Room invalidation updates an aggregate statistics flow. Worker completion updates last-upload
metadata. These values feed `TrackLiteDebugState` and the sample dashboard without exposing events
or database APIs.
