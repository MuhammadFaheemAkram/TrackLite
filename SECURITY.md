# Security Policy

## Supported versions

TrackLite is currently a pre-release showcase. Security fixes are applied to the latest `main`
branch. Once versioned artifacts are published, this table will list supported release lines.

| Version | Supported |
| --- | --- |
| `main` / latest | Yes |
| Older snapshots | No |

## Reporting a vulnerability

Do not open a public issue for a suspected vulnerability.

Use the repository's **Security → Report a vulnerability** workflow (GitHub private vulnerability
reporting) when available. If the repository is hosted elsewhere, contact the maintainers through a
private channel identified by that host.

Include:

- affected commit or version;
- impact and realistic attack scenario;
- reproduction steps or a minimal proof of concept;
- affected Android versions or host configurations;
- suggested mitigation, if known.

Maintainers should acknowledge a complete report within five business days, investigate privately,
and coordinate disclosure after a fix is available. Timelines may vary with severity and project
availability.

## Security considerations for integrators

- The included API is fake and is not a secure production transport.
- Do not place secrets or sensitive personal data in event properties.
- Do not log API keys, payloads, authentication material, or user identifiers in production.
- Define consent, disclosure, retention, deletion, and data-governance behavior for your product.
- Review WorkManager, Room, backup, and device-compromise implications for your threat model.

## Scope

Vulnerabilities in TrackLite source and its direct configuration are in scope. Issues in Android,
third-party dependencies, GitHub Actions, or a consuming application should also be reported to the
responsible upstream project when appropriate.
