# Contributing to TrackLite

Thanks for helping improve TrackLite. Contributions should preserve the project's primary goal: a
clear, production-inspired Android SDK reference with a small public API and well-tested reliability
behavior.

## Before you start

- Read the [Code of Conduct](CODE_OF_CONDUCT.md).
- Search existing issues before opening a duplicate.
- Use an issue to discuss large API, schema, or architecture changes first.
- Report vulnerabilities through the private process in [SECURITY.md](SECURITY.md).

## Development setup

1. Install Android Studio with Android SDK 36.1 and an API 35 emulator.
2. Use Java 17 to run Gradle; the modules emit Java 11-compatible bytecode.
3. Clone the repository and open its root directory.
4. Let Android Studio sync the checked-in Gradle wrapper.

Verify the project:

```bash
./gradlew :tracklite:testDebugUnitTest :sample-app:testDebugUnitTest
./gradlew :tracklite:lintDebug :sample-app:lintDebug
./gradlew :tracklite:assembleDebug :sample-app:assembleDebug
```

With an emulator or device:

```bash
./gradlew :tracklite:connectedDebugAndroidTest :sample-app:connectedDebugAndroidTest
```

## Branch and commit style

Create a focused branch from `main`. Use Conventional Commit-style messages where practical:

- `feat(sdk): ...`
- `fix(worker): ...`
- `test(storage): ...`
- `docs(project): ...`
- `refactor(pipeline): ...`

Keep commits reviewable and avoid mixing formatting-only changes with behavior changes.

## Design expectations

- Keep public types minimal and document additions.
- Retain application context, never an Activity context.
- Do not perform disk or network work on the caller's thread.
- Preserve event durability and explicit delivery states.
- Include Room migrations and schema exports for database changes.
- Keep secrets and event payloads out of logs.
- Prefer constructor-injected contracts for testable internals.

## Tests

Every behavior change should include the narrowest useful test. Add:

- JVM tests for pure logic and orchestration;
- Turbine tests for Flow behavior;
- Room instrumentation tests for SQL and migrations;
- worker instrumentation tests for background outcomes;
- Compose tests for visible sample behavior.

Do not use arbitrary sleeps when a deterministic dispatcher, worker result, or Flow emission can
synchronize the assertion.

## Documentation

Update the README and relevant files under `docs/` when changing public API, event lifecycle,
delivery guarantees, retry behavior, testing commands, or roadmap status.

## Pull requests

Complete the pull request template, explain tradeoffs, and include verification commands. CI must
pass before merge. Reviewers may request a smaller API, an explicit migration, or additional failure
tests even when the happy path works.
