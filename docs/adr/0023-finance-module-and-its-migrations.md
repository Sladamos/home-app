# 0023. Finance module and its migrations

- Status: Accepted
- Date: 2026-12-07

## Context

HomeApp 2.0 loads modules from folders (ADR-0019) and lets the owner choose them (ADR-0021). Finance is the second module. It starts as an empty page so that the whole path can be checked before any finance feature exists: building, packaging, signing, choosing, updating and starting next to the library in one database.

ADR-0006 gives every module its own migration history. The library still migrates through Spring Boot's Flyway auto-configuration (`spring.flyway.*` in `books-module.properties`). Spring Boot backs off as soon as any bean of type `Flyway` exists, so a second module that declared one would silently stop the library migrations. The auto-configuration also scans `db/migration` by default, so finance scripts placed there would be applied a second time into a shared `flyway_schema_history`.

## Decision drivers

- Installing or removing finance must never change how the library migrates.
- Each module keeps its data apart and can be removed without touching the others' tables.
- No feature work in finance until the module path is proven.

## Considered options

1. Every module, the library included, runs its own Flyway bean now.
2. The library keeps the auto-configuration; finance runs Flyway itself in a bean that is not a `Flyway`.

## Decision

We will choose option 2.

- `home-app-finance` is a Maven module that depends only on `home-app-core`. `FinanceModule` describes it as `finance` at `/finance`, with a dollar icon and the teal accent.
- While finance keeps no data it has no migrations: it creates no schema and no table, not even a migration history. Its migrations (own schema `finance`, own history `flyway_finance_history`, run by a bean that is not a `Flyway`, scripts outside `db/migration`) arrive with its first table.
- The core turns the Flyway auto-configuration off unless a module asks for it with `home-app.migrations.shared=true`. The library asks for it; a HomeApp with only finance therefore creates no `flyway_schema_history`.
- Every module now has a look: `ModuleLook(icon, accent)`. The module menu shows each module in its own colour, and the finance web client uses the teal accent.
- The finance package is built and released like the library (`finance-v*` tags, signed zip, description, notes) but is not bundled into the MSI: owners choose it in the wizard or in the modules window.

## Consequences

### Positive
- The library migrates exactly as before; tests check it with and without finance.
- Choosing finance leaves the database untouched until finance has something to keep; removing it later only stops loading it, as ADR-0021 promises.

### Negative / trade-offs
- Two ways of running Flyway exist until the library moves to its own bean.

### Follow-ups
- Move the library to its own migrations bean (ADR-0006 as first planned) and drop `home-app.migrations.shared`.
