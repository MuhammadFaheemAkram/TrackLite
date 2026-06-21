# Testing TrackLite

## Test strategy

TrackLite uses the smallest useful test environment for each responsibility:

| Layer | Environment | Tools |
| --- | --- | --- |
| Validation, mapping, batching, retry math | JVM | JUnit |
| Repository, upload, scheduler, manager | JVM | JUnit, MockK, coroutines-test |
| Flow emissions | JVM / Android | Turbine |
| DAO and aggregate SQL | Android instrumentation | In-memory Room |
| Worker outcomes and state recovery | Android instrumentation | WorkManager testing, Room |
| Dashboard integration | Android instrumentation | Compose UI testing |

## JVM tests

```bash
./gradlew :tracklite:testDebugUnitTest :sample-app:testDebugUnitTest
```

The suite covers configuration, DTO/entity mapping, JSON payloads, batching, repository delegation,
upload success/failure/partial acknowledgement, exponential delay calculation, unique request
construction, FIFO flush ordering, user snapshots, debug state, and fake network flows.

## Android instrumentation tests

Start an emulator or connect a device, then run:

```bash
./gradlew :tracklite:connectedDebugAndroidTest :sample-app:connectedDebugAndroidTest
```

SDK device tests validate real SQLite queries, status transitions, aggregate statistics, worker
success/retry/recovery/exhaustion, interrupted `SENDING` recovery, Flow invalidation, and persisted
last-upload time. Sample tests validate the application ID, dashboard content, and user interaction.

## Build and lint

```bash
./gradlew \
  :tracklite:lintDebug \
  :sample-app:lintDebug \
  :tracklite:assembleDebug \
  :sample-app:assembleDebug \
  :tracklite:assembleDebugAndroidTest \
  :sample-app:assembleDebugAndroidTest
```

## Room schemas

Room schema JSON under `tracklite/schemas/` is committed. Any schema change must include:

1. a database version increment;
2. an explicit migration;
3. updated exported schema;
4. migration tests from every supported version.

## Determinism

- Fake API tests use failure rates `0.0` or `1.0` and zero delay.
- Coroutine tests inject test dispatchers.
- Network tests use `FakeNetworkMonitor`.
- Worker tests control configuration through WorkManager input data.
- Assertions synchronize on Flow or worker completion instead of arbitrary sleeps.

## CI

GitHub Actions runs a fast Ubuntu job for JVM tests, lint, and all debug artifacts. A second
hardware-accelerated emulator job runs SDK and sample instrumentation tests on API 35. CI uses the
checked-in Gradle wrapper and Java 17 to run the Android toolchain.

## Adding tests

Place pure logic under `src/test`, Android framework/Room/worker tests under `src/androidTest`, and
sample UI tests in the sample module. Prefer state or behavior assertions over implementation-call
verification unless testing an orchestration boundary.
