# Retry Strategy

## Goals

- Preserve failed events.
- Avoid immediate retry loops and battery drain.
- Recover after process interruption.
- Stop retrying poison events after a configured limit.
- Keep scheduling compatible with Android background restrictions.

## Exponential backoff

Work requests use `BackoffPolicy.EXPONENTIAL` with a one-minute base. The intended progression is:

| Attempt | Approximate delay |
| ---: | ---: |
| 1 | 1 minute |
| 2 | 2 minutes |
| 3 | 4 minutes |
| 4 | 8 minutes |

WorkManager timing is inexact and may be delayed by constraints, quotas, or system optimization.
`ExponentialBackoffRetryPolicy` provides deterministic, overflow-safe calculation for tests and
documents the policy represented by the work request.

## Event retry count

`retryCount` belongs to each persisted event. A failed batch increments it atomically. On worker
startup, only rows where `retryCount < maxRetryCount` are returned to `PENDING`. This count survives
process recreation and replacement work.

WorkManager's `runAttemptCount` is separate. It protects failures that occur outside normal event
processing, while the event count governs whether a particular row remains eligible.

## Outcome matrix

| Condition | Event state | Worker result |
| --- | --- | --- |
| Empty queue | unchanged | success |
| Complete acknowledgement | `SENT` | success |
| Failure below retry cap | `FAILED` | retry |
| Failure at retry cap | `FAILED` | failure |
| Unexpected worker error below cap | recoverable state | retry |
| Unexpected worker error at cap | recoverable state | failure |
| Worker cancellation | batch retained/recovered | cancellation propagates |

## Recovery

Normal cancellation marks the active batch failed. A hard process death can interrupt that update,
so the next worker moves stale `SENDING` rows to `PENDING` before uploading.

## No hot loop

The upload manager never retries a failed batch inline. It completes the snapshot, persists
outcomes, and lets WorkManager decide when another attempt is allowed.

## Future classifications

A real backend should classify failures:

- retry timeouts, connectivity failures, HTTP 408, 429, and most 5xx responses;
- honor server `Retry-After` where practical;
- treat authentication and malformed payload responses as terminal until configuration changes;
- record sanitized diagnostics without exposing API keys or event payloads.
