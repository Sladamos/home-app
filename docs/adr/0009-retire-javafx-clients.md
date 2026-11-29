# 0009. Retire the JavaFX desktop clients

- Status: Proposed
- Date: 2026-11-29

## Context

`home-app-books-desktop`, `home-app-common-desktop` and `home-app-desktop` are
JavaFX clients of the REST API. They will be replaced by the Angular client
(ADR-0008), and the API is going to change (ADR-0007, v2 endpoints). Maintaining
both clients during the rewrite doubles the work.

## Decision

The JavaFX modules are removed from the build after the safety net (Flyway,
characterization tests) is in place. The last version is preserved under the git
tag `v1.0-javafx`.

## Consequences

### Positive
- Smaller build and CI (no headless JavaFX setup).
- API can evolve freely.

### Negative / trade-offs
- No usable desktop UI until the Angular books screens are ready. Acceptable:
  the application is not yet used by anyone else.
