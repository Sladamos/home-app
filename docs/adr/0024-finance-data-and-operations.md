# 0024. Finance data: accounts, operations and kinds of expenses

- Status: Accepted
- Date: 2026-12-11

## Context

Finance gets its first data: accounts with one cash place, operations (income, expense, transfer), kinds of expenses and the kinds shown on the start page. ADR-0023 left its migrations to this moment and asked for an own schema with an own history.

Two facts shape how the migrations can run. The cloud database is reached through a transaction pooler, where a session setting such as `search_path` stays on a shared connection and reaches other clients. And the library baselined every non-empty database without its history as a library from before the migrations, so any table another module left in the default schema made a fresh installation skip the first library script.

## Decision drivers

- The owner decides what an amount means; the application never asks for or shows account balances.
- One purchase can contain things of different kinds and purposes.
- Installing finance must never change how the library migrates (ADR-0023).
- Nothing finance stores may be readable with the public key of the cloud database.

## Considered options

1. Keep the migration history inside the `finance` schema, which makes Flyway change `search_path`.
2. Keep the history as `flyway_finance_history` in the default schema and all the data in `finance`, with every name in the scripts written with its schema.

## Decision

We will choose option 2.

- `FinanceMigrations` runs Flyway in a bean that is not a `Flyway`, after the migrations of other modules and before JPA starts. `search_path` is never changed.
- The library recognises its old database by its own tables instead of by any table (`LibraryBaseline`).
- After every migration the PostgreSQL callback turns on row level security for all finance tables and for the history.
- Amounts are whole grosze in `BIGINT`. An operation has one flow: an income to an account, an expense from an account made of 1 to 100 parts, or a transfer between two accounts. The amount of an expense is the sum of its parts.
- Balances are not stored. Savings accounts show the money paid in over the whole history, without interest.
- Cash is a fixed place: it cannot be renamed, archived or removed, and the web client translates its name.
- An account or a kind that has been used can only be archived, so old operations never lose their names.
- Ending a deposit is one call that adds the transfer and the interest and archives the deposit in one transaction. The client sends the ids of both operations, so repeating the call changes nothing.
- The backup is one JSON file with everything finance keeps. It is written at the start, once a day and before a backup is loaded; the two newest of the current day and the newest of an earlier day stay in the HomeApp backup folder.
- Loading a backup replaces everything in one transaction instead of merging. Amounts that stayed from two different moments would look correct and be wrong.
- The web client loads everything at the start and filters, sums and searches on its own; the API has no search or statistics.

## Consequences

### Positive
- Both modules can be installed in any order into an empty database; tests check them separately and together.
- Changing the period, a filter or the search needs no call to the backend.

### Negative / trade-offs
- One finance table, the migration history, lives outside the `finance` schema. This replaces the own-schema wording of ADR-0023.
- Loading all operations at once is fine for years of home finances, not for an unlimited history.

### Follow-ups
- Debts, money set aside, limits and recurring bills.
