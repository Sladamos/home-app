# 0004. Drop Lombok

- Status: Proposed
- Date: 2026-11-29

## Context

Lombok is used for getters, setters, builders and `equals/hashCode`, including on
JPA entities (`@Data`, `@EqualsAndHashCode` on all fields), which is a known source
of bugs with lazy loading and collections. Since Java 16, records cover most
cases that Lombok was used for.

## Decision

We will remove Lombok from all refactored modules:

- value objects, DTOs, commands and events are Java records,
- JPA entities have hand-written accessors and identity-based `equals/hashCode`,
- loggers are declared explicitly (`LoggerFactory.getLogger(...)`).

The activity module keeps Lombok until its own refactor.

## Consequences

### Positive
- No annotation-processor magic; what you read is what runs.
- No accidental mutability or wrong `equals/hashCode` on entities.
- No compatibility issues with new JDK versions.

### Negative / trade-offs
- More boilerplate in JPA entities.
