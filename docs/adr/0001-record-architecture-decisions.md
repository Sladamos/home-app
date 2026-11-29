# 0001. Record architecture decisions

- Status: Accepted
- Date: 2026-11-29

## Context

HomeApp is being rewritten from a JavaFX desktop application into a modular
Spring Boot backend with an Angular client. Many decisions are being made at once
(architecture, persistence, distribution). Without a record, the reasoning behind
them is lost and decisions get silently reverted or re-discussed.

## Decision

We will keep Architecture Decision Records in `docs/adr`, following the process
described in `docs/adr/README.md`. An ADR is required for any decision that is
hard to reverse or affects more than one module: frameworks, module boundaries,
persistence, public API contracts, security and distribution.

## Consequences

### Positive
- The "why" lives next to the code and is versioned with it.
- New decisions are reviewed before they are implemented.

### Negative / trade-offs
- Small overhead for every significant decision.
