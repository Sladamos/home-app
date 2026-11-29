# 0011. Shared database credentials in local user configuration

- Status: Proposed
- Date: 2026-11-29

## Context

Without a hosted backend (ADR-0010) every installed application connects directly
to the shared PostgreSQL database and storage, so each installation needs
credentials. Credentials must not be committed to the repository nor baked into
the distributed `.exe`.

## Considered options

1. Credentials compiled into the executable.
2. Credentials in an external configuration file per user.
3. A hosted backend that owns the credentials (rejected by ADR-0010).

## Decision

- Credentials are provided in an external YAML file in the user's profile
  (e.g. `%LOCALAPPDATA%/HomeApp/config/application.yml`), loaded via
  `spring.config.import`. Exact layout is an implementation detail.
- The application uses a dedicated PostgreSQL role with only the privileges it
  needs (DML on application tables; DDL only for the role running migrations).
- Storage access uses a separate S3 key limited to the covers bucket.

## Consequences

### Positive
- No secrets in git or in release artifacts.
- A leaked key affects only application data, not the whole Supabase project.

### Negative / trade-offs
- Anyone with access to a user's machine can read the credentials. Accepted for
  two trusted users.
- Must be revisited when user accounts are introduced: at that point clients
  should no longer hold database credentials.
