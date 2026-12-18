# 0021. Choosing modules

- Status: Accepted, changed by ADR-0035 (modules are chosen in the settings instead of the hamster menu)
- Date: 2026-12-07

## Context

ADR-0019 loads every module it finds and ADR-0020 updates them. The owner wants to choose the modules when setting HomeApp up and to add or remove them later without reinstalling.

## Decision

- The choice lives in `%LOCALAPPDATA%/HomeApp/modules/chosen.properties` (`chosen=books,finance`). Without the file every module found is loaded, so existing installations keep working.
- If none of the chosen modules is on disk, every module found is loaded rather than starting HomeApp empty.
- Modules to choose from: the ones installed (bundled or downloaded) plus the newest signed release of every published module. A release carries `HomeApp-<id>-<v>.properties` (the module description), so names and the required core are known before downloading. A module that needs a newer core is shown but cannot be chosen. Without GitHub only the installed modules are offered.
- The first-start wizard asks for modules after the database. The hamster menu opens "Modules" with the same list; saving offers to start HomeApp again.
- Removing a module only stops loading it. Its files and its data in the database stay, so adding it back brings everything back.
- A chosen module that is not installed is downloaded and checked like an update (digest + HomeApp signature) before the choice is saved; a failed download leaves the previous choice.

## Consequences

- At least one module is always chosen.
- The modules window lives in the launcher (Swing), not in a module's web page, because the launcher owns the module folders and the restart.
