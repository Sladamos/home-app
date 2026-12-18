# 0035. Modules and the backup of everything in the settings

- Status: Accepted
- Date: 2026-12-18

## Context

Modules were chosen in a window opened from the hamster menu (ADR-0021), away from every other setting. A backup had to be downloaded in each module separately. The owner wants both on the settings page.

## Considered options

How the page reaches the launcher, which owns the module folders and the restart:

1. Move the choice of modules into the core.
2. A port in the core that the launcher implements and attaches after the start, as it does for notifications.

Who makes the backup of everything:

1. The browser downloads the backup of each module and packs them.
2. The core asks every module through an interface and packs the files.

## Decision

Option 2 in both cases.

- `ModuleManager` is the port. `/api/core/module-choice` lists modules and turns one on (`PUT`) or off (`DELETE`); a separate `PUT` starts HomeApp again. Without the launcher the page shows no modules.
- A switch works at once, so there is nothing to save. The page offers a restart as long as the choice differs from the modules that run. The last module cannot be turned off.
- The hamster menu has no "Modules" any more. The first-start wizard still asks for modules.
- A module implements `ModuleBackup`. `GET /api/core/backup` returns a ZIP with the backup of every running module, the same files the modules give. Each is loaded in its own module.
- When one module fails, there is no file at all and the answer names the module. A backup with a part missing would look complete.

## Consequences

### Positive
- One place for settings and one click for all data.
- A new module joins the backup by implementing one interface.

### Negative / trade-offs
- Modules built with `ModuleBackup` need HomeApp 2.5.0.
- The settings page belongs to the web client of each module, so every module has to be released to show it.
- A module that is turned off is not in the backup, because it does not run.
