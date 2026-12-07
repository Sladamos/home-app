# 0019. HomeApp core and modules loaded from folders

- Status: Accepted
- Date: 2026-12-07

## Context

HomeApp grows past the library: a finance module comes next. The owner wants to choose modules when installing, get updates only for the modules installed, release each module on its own with its own version, and see what is new in plain words.

## Decision drivers

- One installer for the core, modules added without reinstalling it.
- Modules share the database (each in its own schema or tables) and one desktop process.
- Only the newest version is supported; no plugin marketplace.

## Considered options

1. One package with every module, switched on and off by settings.
2. Separate desktop apps per module.
3. A core that loads module packages from folders at start.

## Decision

We will ship a core (`home-app-core` plus the launcher) and load modules from folders at start (option 3).

- A module package holds `module.properties` (id, version, the oldest core it works with), `lib/` with the module jar and the libraries the core does not have, `web/<id>/` with its web client, and `changes.json` with what is new.
- The launcher looks in `<install folder>/app/modules` (bundled) and `%LOCALAPPDATA%/HomeApp/modules/<id>/<version>` (downloaded), keeps the newest version of each module that works with the running core, and puts their jars into one class loader whose parent is the core's.
- Spring starts with that class loader, so modules register through `HomeAppModule` beans and the core lists them at `GET /api/core/modules`.
- Each module's web client is served under `/<id>/`; `/` opens the first module.
- Libraries that Spring itself integrates with (JPA, Flyway, validation) live in the core, because classes of the core cannot see classes that only a module has.
- Module releases are tagged `<id>-v<version>`. Pull requests that change what a user sees add `changes/<module>/<name>.md` with a Polish and an English line, collected into `changes.json` on release.

## Consequences

### Positive
- Modules are released and updated on their own.
- The core does not depend on any module.

### Negative / trade-offs
- Class data sharing does not cover module classes, so their part of the start is not sped up.
- A library a module needs that the core integrates with has to move into the core.

### Follow-ups
- Module updater with checksums, signatures and rollback.
- Choosing modules in the first-start window and in settings.
- Moving 1.8.x installs to the core 2.0 with the library module.
