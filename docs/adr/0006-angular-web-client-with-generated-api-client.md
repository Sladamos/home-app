# 0006. Angular web client with an API client generated from OpenAPI

- Status: Proposed
- Date: 2026-11-29

## Context

The JavaFX client is being replaced by a web client. The team (one developer)
works professionally with Java and Angular. Hand-written DTO interfaces in the
frontend drift from the backend over time.

## Considered options

1. Angular.
2. React.

## Decision

- The client is an Angular application in `home-app-web` using standalone
  components, signals and lazy-loaded routes per functional module.
- The backend publishes an OpenAPI document (springdoc). The TypeScript API client
  is generated from it; no DTOs are written by hand.
- The OpenAPI document is committed as a snapshot and verified by a test, so API
  changes are visible in pull requests.
- Modules are registered in a client-side module registry that builds navigation,
  preparing for per-user module access.

## Consequences

### Positive
- Contract changes break the frontend build instead of failing at runtime.
- Deepens skills in the stack used professionally.

### Negative / trade-offs
- Node/npm toolchain added to the build.
