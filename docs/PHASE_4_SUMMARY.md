# Phase 4 Summary — Retry and Background Uploads

## Phase Goal

Move analytics delivery out of the SDK's process-bound coroutine scope and into durable Android
background work. Add bounded retry eligibility, exponential backoff, immediate and periodic
scheduling, and worker tests that verify recovery without losing failed events.

## What Was Implemented

- Added WorkManager runtime and testing support.
- Added configurable `maxRetryCount` to `TrackLiteConfig` with a default of four.
- Enforced WorkManager's 15-minute minimum periodic interval in configuration validation.
- Added `ExponentialBackoffRetryPolicy` with overflow-safe delay calculation.
- Added Room queries that requeue only failed events below the configured retry cap.
- Added stale `SENDING` recovery so interrupted batches return to `PENDING` on worker startup.
- Added retryable-failure counting so workers distinguish retryable and terminal outcomes.
- Added `UploadWorker` as a `CoroutineWorker` that composes Room, repository, upload manager, and
  fake API after process recreation.
- Added unique one-time work for manual flushes and unique periodic work for scheduled uploads.
- Added connected-network constraints and one-minute exponential WorkManager backoff.
- Updated SDK initialization to schedule periodic uploads.
- Updated `TrackLite.flush()` to schedule durable immediate work after prior track commands persist.
- Updated shutdown to cancel TrackLite's immediate and periodic work.
- Added retry policy, scheduler, flush-order, DAO limit, and worker integration tests.

## SDK Concepts Demonstrated

- **Durable scheduling:** WorkManager persists upload intent beyond process and device restarts.
- **Bounded retries:** event-level retry counts prevent poison events from looping indefinitely.
- **Idempotent scheduling:** unique work names coalesce or replace duplicate scheduling requests.
- **Separation of concerns:** the worker composes and invokes the existing upload pipeline rather
  than embedding batching or API behavior itself.
- **Recoverable state:** failed rows remain in Room and eligible rows return to `PENDING` before a
  retry attempt.
- **Terminal failure:** exhausted rows remain inspectable while WorkManager stops retrying them.
- **Configuration propagation:** immutable worker input data carries batch and retry settings across
  process recreation.

## Android Concepts Demonstrated

- `CoroutineWorker` for suspend background tasks.
- `OneTimeWorkRequest` for manual flushes.
- `PeriodicWorkRequest` with Android's minimum 15-minute interval.
- Unique work policies for replacement and configuration updates.
- `NetworkType.CONNECTED` constraints.
- `Result.success()`, `Result.retry()`, and `Result.failure()` worker outcomes.
- Exponential WorkManager backoff configuration.
- `TestListenableWorkerBuilder` for direct worker testing.
- Instrumented worker tests using the real Room database implementation.

## Event Flow

```text
TrackLite.initialize(config)
          ↓
unique periodic UploadWorker

TrackLite.flush()
          ↓
unique one-time UploadWorker
          ↓
recover interrupted SENDING as PENDING
          ↓
requeue FAILED where retryCount < maxRetryCount
          ↓
upload PENDING batches
          ↓
success ───────────────→ SENT → Result.success()
          │
          └ failure → FAILED + retryCount
                         ↓
             below limit? ─ yes → Result.retry()
                         │          1m → 2m → 4m → 8m
                         no
                         ↓
                  Result.failure()
```

## Important Files Added

- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/retry/ExponentialBackoffRetryPolicy.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/worker/UploadWorker.kt`
- `tracklite/src/main/java/bitfuse/tracklite/sdk/internal/worker/UploadScheduler.kt`
- `tracklite/src/test/java/bitfuse/tracklite/sdk/internal/retry/ExponentialBackoffRetryPolicyTest.kt`
- `tracklite/src/test/java/bitfuse/tracklite/sdk/internal/worker/UploadSchedulerTest.kt`
- `tracklite/src/test/java/bitfuse/tracklite/sdk/internal/TrackLiteManagerTest.kt`
- `tracklite/src/androidTest/java/bitfuse/tracklite/sdk/internal/worker/UploadWorkerTest.kt`

## Important Classes Added

- `ExponentialBackoffRetryPolicy` — validates retry limits and calculates deterministic delays.
- `UploadWorker` — durable WorkManager entry point for the analytics pipeline.
- `UploadScheduler` — builds and owns immediate/periodic unique work requests.

## Interview Notes

- Coroutines do not survive process death; WorkManager is appropriate for guaranteed, deferrable
  analytics delivery that should continue after the app leaves the foreground.
- Periodic WorkManager intervals cannot be shorter than 15 minutes and are not exact alarms.
- `Result.retry()` delegates timing to the request's backoff policy; retry loops and delays should
  not be implemented by sleeping inside the worker.
- WorkManager's run-attempt count and an event's retry count solve different problems. TrackLite
  persists per-event counts so terminal decisions survive replacement work and process recreation.
- Unique periodic work with `UPDATE` applies new SDK configuration without creating duplicate
  schedules. Immediate work with `REPLACE` makes an explicit flush supersede stale pending work.
- Input `Data` must contain everything needed to reconstruct execution because in-memory SDK state
  may not exist when Android starts the worker.
- Exhausted analytics events should remain available for observability rather than being silently
  deleted.

## Learning Checklist

- [x] Calculate exponential delays of 1, 2, 4, and 8 minutes.
- [x] Configure a maximum retry count.
- [x] Requeue only eligible failed events.
- [x] Build a `CoroutineWorker` around the existing pipeline.
- [x] Return success, retry, and terminal failure correctly.
- [x] Configure exponential WorkManager backoff.
- [x] Require connected network for upload work.
- [x] Schedule unique immediate and periodic requests.
- [x] Preserve `track()` before `flush()` ordering.
- [x] Test worker success, failure, retry recovery, and exhaustion on Android.

## Future Improvements

- Add a real network monitor and react immediately when connectivity returns.
- Persist next-eligible-at timestamps for server-directed or per-event retry scheduling.
- Classify retryable transport/server failures separately from permanent client errors.
- Inject the API implementation through a worker factory for production backends and richer tests.
- Surface worker state, last upload time, and retry counts in the debug dashboard.
- Add end-to-end WorkManager scheduling tests with the WorkManager test driver.
