# 0010. Zero-cost distribution as a self-contained Windows executable

- Status: Proposed
- Date: 2026-11-29

## Context

The application has two users on Windows machines. There is no budget for hosting.
Users should start the application by double-clicking an `.exe`, without installing
Java or Node.

## Decision drivers

- Zero recurring cost.
- No technical setup for the second user.
- Shared data between both users.

## Considered options

1. Hosted backend (cloud VM or PaaS) plus browser – rejected: cost, or free tiers with sleep/limits.
2. Electron or Tauri wrapper – additional technology stack for little benefit.
3. Spring Boot serving the built Angular app, packaged with `jpackage`.

## Decision

- Maven builds the Angular application and packages it into the Spring Boot jar (`static/`).
- `jpackage` produces a Windows `.exe` with a bundled JRE.
- On start the application picks a free local port and opens the default browser;
  only one instance may run at a time.
- Shared data lives in Supabase Free (PostgreSQL + Storage); a local profile
  (H2 + folder) works fully offline.
- Releases: pushing a tag `vX.Y.Z` triggers GitHub Actions (Windows runner),
  which builds the `.exe` and publishes a GitHub Release with a changelog
  generated from Conventional Commits.
- Supabase Free pauses inactive projects after a week; a scheduled GitHub Actions
  workflow keeps the project active, and the application writes local JSON backups.

## Consequences

### Positive
- Zero cost: GitHub Actions, GitHub Releases and Supabase Free.
- Reproducible releases from CI, never from a developer machine.

### Negative / trade-offs
- Each client connects directly to the database (see ADR-0011).
- Updates are manual (download a new release) until an update check is added.
- Dependence on Supabase Free limits and policies.
