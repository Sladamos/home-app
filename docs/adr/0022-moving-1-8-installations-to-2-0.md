# 0022. Moving 1.8.x installations to 2.0

- Status: Accepted
- Date: 2026-12-07

## Context

Installations of HomeApp 1.8.x update themselves from GitHub: they take the newest release tagged `books-pc-v*` that has an `.msi`. Version 2.0 splits HomeApp into the core and modules (ADR-0019 to ADR-0021). Owners of 1.8.x must get 2.0 without losing their library, settings or cloud connection.

## Decision

- Every computer release names its part and ends in `-pc`: the core is `core-pc-v*` (the MSI), the library module `books-pc-v*` and the finance module `finance-pc-v*` (signed zips). The core looks for `core-pc-` installers; modules are read only from `<module>-pc-v*` releases that carry the module package.
- 1.8.x looks for `books-pc-` releases with an `.msi`, so one bridge release carries the 2.0 core to it: `books-pc-v2.0.0` holds the library module 2.0.0 and, uploaded to it by hand, the same signed core MSI `HomeApp-2.0.0.msi` as `core-pc-v2.0.0`. Later `books-pc` releases have no MSI, so 1.8.x never sees anything past the bridge, and the core ignores the bridge because its tag is not `core-pc-`.
- The 2.0 MSI bundles the library module in `app/modules/books`, so the library is there right after the update, before any module download.
- Nothing moves on disk: the configuration, the database (`flyway_books_history`, the same 15 migrations), covers and backups stay where 1.8.x keeps them. Without `modules/chosen.properties` every module on disk is loaded, and the MSI holds only the library: the update never installs the finance module or any other one. The release refuses an installer that bundles another module, and modules that are not installed are offered unchecked.
- The first start after an older HomeApp shows the "updated" bubble for the core. An installation counts as older when its configuration or data existed before this start and HomeApp has not remembered a core version yet. A new installation stays quiet.
- Test releases are built from a branch as `0.0.N` and marked as pre-releases: only test builds of HomeApp (version `0.x`) see them, for the core and for modules alike.

## Release order (only on the owner's word)

1. Test releases `0.0.N` of `core-pc` and `books-pc`, installed over a copy of a 1.8.x installation.
2. `core-pc-v2.0.0` (the core MSI with the library bundled).
3. `books-pc-v2.0.0` (the library module package, signed).
4. The bridge: `gh release upload books-pc-v2.0.0` with `HomeApp-2.0.0.msi` and `HomeApp-2.0.0-changes.json` downloaded from `core-pc-v2.0.0`.

## Consequences

- Checked on app images: a book saved by 1.8.5 is read by 2.0 from the same folder, Flyway reports the schema up to date and the library module loads.
- Tags say which part of the computer app changed, and the phone keeps `books-mobile-v*`.
- The bridge is a one-time manual step; skipping it leaves 1.8.x installations on 1.8.x.
