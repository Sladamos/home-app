# 0002. Modular monolith with Spring Modulith

- Status: Proposed
- Date: 2026-11-29

## Context

The application consists of independent functional areas (books, activity, more
in the future), each of which may be enabled per user later. It is used by two
people and runs on their own machines (see ADR-0010). Today the areas are separate
Maven modules assembled by `home-app-backend`, but nothing prevents one module
from depending on another module's internals.

## Decision drivers

- Clear boundaries between functional areas (books must not know about activity).
- One process and one deployable: no infrastructure budget, no network between services.
- Ability to extract a module later if ever needed.

## Considered options

1. Microservices (one service per area).
2. Modular monolith with boundaries enforced only by convention.
3. Modular monolith with boundaries verified by Spring Modulith (plus Maven modules).

## Decision

We will build a modular monolith. Each functional area is a Maven module and an
application module in the sense of Spring Modulith. Boundaries are verified by a
test (`ApplicationModules.of(...).verify()`). Modules communicate only through
their public API or through application events.

## Consequences

### Positive
- Boundary violations fail the build instead of being found in review.
- Simple runtime: one JVM, one database, one transaction model.
- Generated module documentation (C4/PlantUML) for free.

### Negative / trade-offs
- All modules are released together.
- Developers must learn Modulith conventions (package layout, `internal` packages, events).

### Follow-ups
- Activity is treated as a legacy module and is excluded from strict rules until its own refactor.
