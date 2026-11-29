# 0006. Per-module migration history

- Status: Accepted
- Date: 2026-11-30

## Context

ADR-0004 introduces Flyway. Books and activity share one database. With a single
Flyway instance their versioned migrations share one sequence, so each module
would need to know the next free version number of the other modules.

## Considered options

1. One Flyway instance, one global version sequence for all modules.
2. One Flyway instance per module, each with its own migration location and history table.

## Decision

Each module runs its own Flyway instance:

- migrations in `db/migration/<module>` (e.g. `db/migration/books`),
- history table `flyway_<module>_history` (e.g. `flyway_books_history`),
- versions numbered independently per module, starting at `V1`.

Spring Boot's default Flyway auto-configuration is disabled; each module registers
its own migration bean. Table names are prefixed or otherwise unique across modules.

## Consequences

### Positive
- Modules evolve their schema independently, in line with ADR-0002.
- A module can later move to its own database or schema without rewriting history.

### Negative / trade-offs
- Custom configuration instead of Spring Boot defaults.
- Migration order between modules is not defined; cross-module foreign keys are not allowed.
