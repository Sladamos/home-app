# 0005. Schema migrations with Flyway on H2 and PostgreSQL

- Status: Accepted
- Date: 2026-11-29

## Context

The schema is currently created by Hibernate (`ddl-auto=update`). It cannot
rename or remove columns, transform data, or guarantee the same schema in every
environment. The application runs on a local H2 file database and on a shared
PostgreSQL database (Supabase Free, 500 MB). Both already contain real data.

## Decision drivers

- Repeatable, reviewable schema changes, including data migrations.
- The same migration scripts on H2 and PostgreSQL.
- No data loss for existing databases.

## Considered options

1. Keep `ddl-auto=update`.
2. Liquibase.
3. Flyway with plain SQL migrations.

## Why not Liquibase

Liquibase is a valid choice, but its strengths do not pay off here:

- Database-agnostic changelogs (XML/YAML/JSON) add an abstraction layer over SQL.
  We target only PostgreSQL-compatible SQL, so plain SQL migrations are simpler to
  write, review and debug.
- Automatic rollback and preconditions are not needed: we roll forward with a new
  migration instead of rolling back.
- Flyway has fewer concepts (versioned and repeatable migrations, baseline) and a
  conventional file layout, which keeps the learning curve and the configuration small.
- Both are auto-configured by Spring Boot, so integration effort is equal.

## Decision

We will use Flyway with SQL migrations in `src/main/resources/db/migration`
of each module.

- `V1` is a snapshot of the current schema; existing databases are adopted with
  `baseline-on-migrate`.
- Hibernate runs with `ddl-auto=validate`.
- H2 runs in `MODE=PostgreSQL`; migrations are written in SQL supported by both.
- Migrations that cannot be expressed in SQL (e.g. moving cover images to file
  storage) are Java-based Flyway migrations.
- Integration tests run migrations against PostgreSQL in Testcontainers, so
  compatibility with Supabase is verified in CI.
- An applied migration is never edited; every change is a new migration.

## Consequences

### Positive
- Schema history is versioned and reviewed like code.
- Schema drift between environments is detected at startup.

### Negative / trade-offs
- Writing portable SQL limits us to the common subset of H2 and PostgreSQL.
- Each module owns its own migration location; table names must be unique across modules.
