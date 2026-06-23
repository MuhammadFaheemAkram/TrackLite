# Phase 3 Summary — Analytics Processing Pipeline

## Phase Goal

Turn the durable Room queue into a complete in-process analytics delivery pipeline. Upload finite
snapshots in configurable batches, isolate backend models from SDK models, record every delivery
outcome, and retain failed events for the retry system introduced in Phase 4.

## What Was Implemented

- Added the `AnalyticsApi` contract and a configurable `FakeAnalyticsApi` implementation.
- Added artificial server latency and probabilistic success/failure simulation.
- Added backend `EventDto` and `UploadResponse` models.
- Added `EventDtoMapper` to isolate the network contract from public SDK models.
- Added reusable `EventBatcher` with validated configurable batch sizes.
- Added `EventUploadManager` with a mutex-protected upload pipeline.
- Added finite queue snapshots so events tracked during a flush wait for the next flush.
- Added complete batch transitions from `PENDING` to `SENDING`, then `SENT` or `FAILED`.
- Treated missing/partial acknowledgements as retryable failures to avoid event loss.
- Converted thrown transport exceptions into persisted failed delivery states.
- Added a FIFO SDK command channel so `track()` and `flush()` execute in call order.
- Wired `TrackLite.flush()` to run the Phase 3 in-process uploader.
- Added batching, API, DTO, upload manager, failure-path, and Room integration tests.

## SDK Concepts Demonstrated

- **Backend abstraction:** delivery code depends on `AnalyticsApi`, not a concrete server.
- **Model isolation:** public events, persistence entities, and network DTOs have distinct roles.
- **Batch processing:** a configurable cap bounds each backend request.
- **At-least-once safety:** uncertain or partial delivery is retained for retry rather than deleted.
- **State machine:** persisted status makes work observable and recoverable.
- **Command serialization:** one FIFO consumer preserves public API call order without blocking the
  host application's thread.
- **Concurrency control:** an upload mutex prevents overlapping flushes inside one SDK instance.
- **Dependency injection by constructor:** deterministic APIs and repositories make the pipeline
  testable without a real backend.

## Android Concepts Demonstrated

- Coroutines and suspend API boundaries for IO work.
- Unlimited `Channel` as a non-blocking FIFO command queue.
- `Mutex` for coroutine-safe upload exclusion.
- Room-backed integration tests that cross database and network layers.
- `Flow`-based synchronization with externally executed Room work.
- Android instrumentation tests for real SQLite and SDK lifecycle behavior.

## Event Flow

```text
TrackLite.track()
      ↓
FIFO SDK command channel
      ↓
Room event (PENDING)
      ↓
TrackLite.flush()
      ↓
finite pending snapshot
      ↓
EventBatcher(batchSize)
      ↓
mark batch SENDING
      ↓
EventDtoMapper → AnalyticsApi
      ↓
complete acknowledgement? ── yes ─→ SENT
      │
      no / exception
      ↓
FAILED + retryCount increment
```

## Important Files Added

- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/network/AnalyticsApi.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/network/FakeAnalyticsApi.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/network/EventDto.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/network/UploadResponse.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/mapper/EventDtoMapper.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/queue/EventBatcher.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/dispatcher/EventUploadManager.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/dispatcher/UploadSummary.kt`
- `tracklite/src/test/java/bitfuse/tracklite/sdk/internal/dispatcher/EventUploadManagerTest.kt`
- `tracklite/src/androidTest/java/bitfuse/tracklite/sdk/internal/dispatcher/EventUploadManagerIntegrationTest.kt`

## Important Classes Added

- `AnalyticsApi` — replaceable backend upload contract.
- `FakeAnalyticsApi` — delayed, failure-capable learning backend.
- `EventDto` — backend-facing event representation.
- `UploadResponse` — complete batch acknowledgement or failure response.
- `EventDtoMapper` — SDK-to-network translation.
- `EventBatcher` — deterministic batch partitioning.
- `EventUploadManager` — pipeline coordinator and delivery state owner.
- `UploadSummary` — internal aggregate result for logs, workers, and future statistics.

## Interview Notes

- Batching lowers request overhead but increases the blast radius of a rejected request; the batch
  size is therefore a product and reliability tradeoff, not just a performance constant.
- A successful HTTP-style response is not enough to delete local work. TrackLite requires every
  event ID in the batch to be acknowledged before marking the batch sent.
- Partial acknowledgement is handled with at-least-once semantics: retrying the whole batch can
  duplicate accepted events, but it cannot silently lose unacknowledged events. A real backend
  should deduplicate by event ID.
- Persist `SENDING` before network IO so observers can distinguish queued work from active work.
- A coroutine dispatcher with parallelism one is not a FIFO guarantee. A single channel consumer
  explicitly preserves command order.
- Snapshotting the pending queue prevents an upload from running forever when producers continue
  tracking events during the flush.
- Retry belongs outside the immediate upload loop; otherwise a failing backend can create a hot
  loop, battery drain, and excessive network traffic.

## Learning Checklist

- [x] Define a suspend fake backend contract.
- [x] Inject deterministic latency and failure behavior for tests.
- [x] Map domain events into dedicated network DTOs.
- [x] Split 100 events into five batches of 20 without reordering.
- [x] Persist `SENDING` before uploading.
- [x] Persist `SENT` only after complete acknowledgement.
- [x] Persist `FAILED` for rejection, partial acknowledgement, and thrown exceptions.
- [x] Preserve `track()` then `flush()` call order without blocking the caller.
- [x] Unit-test happy paths and failure paths with MockK.
- [x] Verify the complete upload pipeline against Room on an emulator.

## Future Improvements

- Recover events stranded in `SENDING` after process interruption.
- Retry eligible failed events with bounded exponential backoff.
- Move immediate and periodic delivery into unique WorkManager jobs.
- Add network constraints and online/offline awareness.
- Add an injectable clock for upload timestamps and deterministic retry scheduling.
- Expose internal upload statistics to the debug dashboard.
- Replace the fake implementation with an optional real HTTP transport while retaining the same
  `AnalyticsApi` contract.
