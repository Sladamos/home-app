# 0046. A broken module does not stop HomeApp

- Status: Accepted
- Date: 2026-12-23

## Context

HomeApp starts every chosen module in one Spring context. One broken module stopped the whole start, and the person got a window asking them to go back by hand (ADR-0043). With more modules and frequent module releases, one bad module should not take the others down. Backups were only checked by unit tests, never from one release to the next.

## Decision drivers

- The modules that work keep working; the person needs to do nothing.
- A version that never started is not offered again.
- A version that started before is not thrown away for one bad start.
- HomeApp says what it did, once, without asking.

## Decision

- `SpringApplicationStarter` names the module behind a failed start (`ModuleCulprit`). It looks at the causes from the deepest one up: a stack frame of a class from the module's folder, or the module's folder in the message, such as Spring's `defined in URL [jar:file:.../modules/finance/1.17.0/...]`. It closes the modules' class loader, so their files can be moved.
- `ModuleIsolation` starts HomeApp again in the same process:
  - with the version before, when the broken version has not started yet. That version is moved aside or marked `rejected` when its files are still open, and put off for good;
  - without the module for this start otherwise. The next start tries it again.
- It repeats this for every module that breaks the start, and it gives up when the failure points at no module that was started. An unreachable cloud is never blamed on a module.
- The tray says it once after the start: "Moduł Finanse wrócił do wersji 1.16.1" or "Moduł Finanse nie uruchomił się".
- The release check now also:
  - breaks a module on purpose, by putting a newer copy with one broken class next to the bundled one, with and without the untried mark;
  - restores a whole backup made by the previous release in the new one and finds the data again.

## Consequences

### Positive

- A bad module release no longer stops HomeApp on either computer.
- Every release proves that the backup of the release before it can be restored.

### Negative / trade-offs

- Every start with a broken module that started before is slower by one failed attempt.
- A failure that does not name the module, such as a failed Flyway migration of books, still shows the window from ADR-0043.
- A core bug hit while a module starts is blamed on that module, so HomeApp starts without it.
