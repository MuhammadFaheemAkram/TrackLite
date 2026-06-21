# Roadmap

## Completed showcase phases

- [x] Phase 1 — SDK foundation, public API, modules, and sample shell
- [x] Phase 2 — Room event queue, repository, mapping, and schema tests
- [x] Phase 3 — fake API, DTOs, batching, upload pipeline, and delivery states
- [x] Phase 4 — WorkManager, retry cap, exponential backoff, and interruption recovery
- [x] Phase 5 — network awareness, users, statistics, persisted metadata, and live dashboard
- [x] Phase 6 — open-source documentation, templates, CI, and project cleanup

## Next: distributable SDK

- [ ] Configure Maven Publish with sources and documentation artifacts
- [ ] Publish signed snapshots and releases
- [ ] Add semantic versioning and automated release notes
- [ ] Add binary API compatibility validation
- [ ] Test consumption from a separate repository

## Next: real transport

- [ ] Add a production HTTP `AnalyticsApi` implementation
- [ ] Authenticate requests without logging secrets
- [ ] Classify retryable and terminal HTTP failures
- [ ] Honor server throttling and `Retry-After`
- [ ] Add backend idempotency by event ID
- [ ] Add request compression and payload-size limits

## Next: storage lifecycle

- [ ] Add migration fixtures and migration CI
- [ ] Configure sent-event retention and cleanup
- [ ] Add maximum queue size and documented eviction policy
- [ ] Persist next-eligible-at timestamps for per-event retry control
- [ ] Encrypt sensitive metadata when product requirements justify it

## Next: developer experience

- [ ] Add Java-friendly overload and API tests
- [ ] Add lifecycle-aware sample collection
- [ ] Add dashboard event drill-down and manual retry controls
- [ ] Add Dokka API reference generation
- [ ] Add benchmark and baseline profile modules
- [ ] Add accessibility and screenshot regression tests

## Non-goals for the showcase

TrackLite is not a production analytics service, does not ship a real backend, and does not claim
compliance with a particular privacy regime. Applications integrating analytics must define their
own consent, disclosure, retention, and data-governance policies.
