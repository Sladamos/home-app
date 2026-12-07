# 0022. Moving 1.8.x installations to 2.0

- Status: Accepted
- Date: 2026-12-07

## Context

Installations of HomeApp 1.8.x update themselves from GitHub: they take the newest release tagged `books-pc-v*` that has an `.msi`. Version 2.0 splits HomeApp into the core and modules (ADR-0019 to ADR-0021). Owners of 1.8.x must get 2.0 without losing their library, settings or cloud connection.

## Decision

- The core keeps the `books-pc-` tag prefix and the MSI. The 1.8.x updater therefore sees `books-pc-v2.0.0` as an ordinary update; no bridge release is needed.
- The 2.0 MSI bundles the library module in `app/modules/books`, so the library is there right after the update, before any module download.
- Nothing moves on disk: the configuration, the database (`flyway_books_history`, the same 15 migrations), covers and backups stay where 1.8.x keeps them. Without `modules/chosen.properties` every module is loaded.
- The first start after an older HomeApp shows the "updated" bubble for the core. An installation counts as older when its configuration or data existed before this start and HomeApp has not remembered a core version yet. A new installation stays quiet.
- Test releases are built from a branch as `0.0.N` and marked as pre-releases: only test builds of HomeApp (version `0.x`) see them, for the core and for modules alike.

## Release order (only on the owner's word)

1. Test releases `0.0.N` of `books-pc` and `books`, installed over a copy of a 1.8.x installation.
2. `books-v2.0.0` (the library module package, signed).
3. `books-pc-v2.0.0` (the core MSI with the library bundled).

## Consequences

- Checked on app images: a book saved by 1.8.5 is read by 2.0 from the same folder, Flyway reports the schema up to date and the library module loads.
- The core release keeps a name that mentions books until a later change can move 2.x installations to a new prefix.
