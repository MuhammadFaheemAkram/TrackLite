# Changelog

All notable changes to TrackLite are documented in this file. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and the project intends to follow
[Semantic Versioning](https://semver.org/) when distributable releases begin.

## Unreleased

### Planned

- Maven publication and signed releases
- Real HTTP analytics transport
- Room migration fixtures and retention cleanup

## 0.1.0 - 2026-06-21

### Added

- Reusable Android library and Compose sample modules
- Public TrackLite facade, configuration, event, and debug-state models
- Room-backed event queue and versioned schema
- Fake analytics server, DTO mapping, batching, and delivery status pipeline
- Exponential retry policy and WorkManager immediate/periodic uploads
- Connected-network constraints and interruption recovery
- User identification, network monitoring, queue statistics, and persisted upload metadata
- Live Compose analytics dashboard
- JVM, Room, WorkManager, Flow, and Compose UI tests
- Open-source documentation, templates, security policy, and GitHub Actions CI
