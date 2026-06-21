## Summary

Describe the problem and the chosen solution.

## Scope

- [ ] Public API
- [ ] Storage or migration
- [ ] Upload/retry behavior
- [ ] WorkManager or connectivity
- [ ] Sample UI
- [ ] Tests only
- [ ] Documentation only

## Reliability checklist

- [ ] Events remain durable through the changed path.
- [ ] Failure, cancellation, and process-recreation behavior was considered.
- [ ] Public API additions are necessary and documented.
- [ ] Room changes include a versioned migration and schema update.
- [ ] Logs and fixtures contain no secrets or sensitive event data.

## Verification

List commands and devices/emulators used.

```text
./gradlew :tracklite:testDebugUnitTest :sample-app:testDebugUnitTest
./gradlew :tracklite:lintDebug :sample-app:lintDebug
```

## Screenshots

Include before/after images for visible sample-app changes, or write “Not applicable.”
