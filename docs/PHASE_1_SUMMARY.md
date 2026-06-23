# Phase 1 Summary — SDK Foundation

## Phase Goal

Establish TrackLite as a reusable Android library rather than an application feature. Define a
small integration surface, keep implementation details internal, and prove the module boundary
with a Compose sample client.

## What Was Implemented

- Replaced the single starter app structure with `:tracklite` and `:sample-app` modules.
- Added the `TrackLite` process-wide facade with initialization, tracking, flush, user, and shutdown
  operations.
- Added validated `TrackLiteConfig` and immutable `TrackLiteEvent` public models.
- Added an internal `TrackLiteManager` as the first orchestration boundary.
- Integrated the library into a Compose sample app.
- Created a themed placeholder dashboard with SDK status, future metrics, and a demo event action.
- Added configuration unit tests and initial project documentation.

## SDK Concepts Demonstrated

- **Facade API:** integrations use one stable entry point instead of constructing an object graph.
- **API surface control:** only integration contracts are public; the manager is `internal`.
- **Dependency direction:** the sample depends on the SDK, never the reverse.
- **Configuration object:** optional behavior can evolve without growing the initializer signature.
- **Lifecycle contract:** consumers explicitly initialize and may clear or shut down SDK state.
- **Defensive validation:** invalid API keys, event names, user IDs, and scheduling values fail early.

## Android Concepts Demonstrated

- Android application and library module separation.
- Application-context ownership to avoid retaining an Activity.
- Gradle version catalogs and project dependencies.
- Compose theming, previews, stateless UI callbacks, and edge-to-edge layout.
- Local JVM test source sets and Android instrumentation test source sets.

## Event Flow

```text
TrackLite.track(eventName, properties)
                ↓
        TrackLiteManager
                ↓
 validate + create TrackLiteEvent
                ↓
 debug log only (Phase 1 placeholder)
```

Room persistence intentionally begins in Phase 2. The Phase 1 implementation does not claim
durability and keeps that future behavior behind the manager boundary.

## Important Files Added

- `tracklite/build.gradle.kts` — Android library configuration.
- `tracklite/src/main/AndroidManifest.xml` — minimal library manifest.
- `tracklite/src/main/java/bitfuse/tracklite/sdk/TrackLite.kt` — public SDK facade.
- `sample-app/build.gradle.kts` — consuming application configuration.
- `sample-app/src/main/java/bitfuse/tracklite/sample/MainActivity.kt` — sample integration and dashboard.
- `README.md` — setup, usage, architecture, and roadmap.

## Important Classes Added

- `TrackLite` — stable public entry point.
- `TrackLiteConfig` — validated SDK options.
- `TrackLiteEvent` — immutable public event representation.
- `TrackLiteManager` — internal coordinator and future composition root.
- `MainActivity` — sample host proving library consumption.

## Interview Notes

- A library module produces an AAR and must not own an application ID or launcher activity.
- A narrow API reduces semantic-versioning risk because internal storage and delivery mechanisms
  can change without breaking client code.
- An analytics SDK should retain `applicationContext`, not an Activity context, because SDK
  lifetime usually spans multiple screens.
- A singleton facade is ergonomic for analytics, but state ownership and thread safety must be
  explicit. TrackLite serializes lifecycle changes and uses an internal manager instance.
- Persistence should be introduced behind a repository contract rather than leaked through the
  public API.

## Learning Checklist

- [x] Explain the difference between an Android app module and library module.
- [x] Configure one module to consume another.
- [x] Design a minimal SDK facade.
- [x] Hide implementation classes with Kotlin `internal` visibility.
- [x] Validate configuration at construction time.
- [x] Avoid leaking Activity contexts.
- [x] Build a Compose sample shell and preview.
- [x] Add initial JVM and instrumentation test locations.

## Future Improvements

- Persist events and delivery status with Room.
- Introduce repository and queue contracts with deterministic tests.
- Add coroutine dispatchers and observable `Flow` state.
- Upload bounded batches to a configurable fake API.
- Schedule immediate and periodic work through WorkManager.
- Implement exponential retry, network awareness, and live dashboard statistics.
- Publish complete architecture, testing, security, contribution, and CI documentation.
