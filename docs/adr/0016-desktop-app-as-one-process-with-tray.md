# 0016. Desktop app as one process with a tray icon

- Status: Accepted
- Date: 2026-12-02

## Context

The library used to be a JavaFX window. The new client is an Angular page (ADR-0005)
talking to the books API, so running it meant starting a backend and a web server by
hand. The owner and one more person use it on Windows and expect to double-click an icon,
see the library and close it like any other program. Closing must be clean: H2 keeps
committed changes safe only when the database is shut down properly on old files, and a
clean shutdown is the safe default for every file.

## Decision drivers

- One double-click starts everything; no Java or Node installed on the machine.
- The library opens in the browser people already use.
- A clear way to close the app that shuts the database down.
- Starting it twice must not start a second server on the same data.
- Settings saved by the page (language, theme) survive restarts.
- Nothing is reachable from other computers on the network.

## Considered options

1. One Spring Boot jar serving the API and the built web client, packaged with `jpackage`
   as an app image with its own runtime, plus a tray icon.
2. Electron or Tauri wrapping the web client and starting the jar as a child process.
3. A Windows service with a desktop shortcut to the browser.

## Decision

We use option 1, in a new module `home-app-launcher`.

- The launcher starts the books application (`com.sladamos.Main`). The `activity` module
  stays out until it is refactored, because it still creates its tables with
  `ddl-auto=update` and would change the library database.
- The Maven profile `desktop` builds the web client with `frontend-maven-plugin` into
  `static/` of the jar and runs `jpackage --type app-image`. Without the profile the module
  builds and tests like any other, so the normal CI job needs no Node.
- Page routes such as `/books/trash` fall back to `index.html`; `/api/…`, `/actuator/…`
  and missing files keep answering 404.
- The server listens on `127.0.0.1` only. It prefers port 41810 so the page keeps the
  same address, and with it its saved language and theme; if that port is taken it takes
  any free one.
- A file lock in `%LOCALAPPDATA%\HomeApp\instance.lock` allows one running instance. The
  running one writes its address to `instance.address`; a second start only opens that
  address in the browser and exits.
- The tray icon (the hamster) opens the library on click and has "Close HomeApp", which
  closes the Spring context, and with it the database, before the process exits. Windows
  log-off runs the same shutdown through the JVM shutdown hook.
- Pushing a tag `vX.Y.Z` builds the app image on a Windows runner and attaches a zip to a
  GitHub release with generated notes. Tests are not repeated there: the same commit
  already passed CI on Linux, and the Windows runner cannot start the Linux containers
  the PostgreSQL tests need.

## Consequences

### Positive
- No installer and no prerequisites: the zip can be unpacked anywhere and started.
- The web client and the API share one origin, so there is no CORS or proxy setup.
- Clean shutdown is one click away and is the only way the app normally ends.

### Negative / trade-offs
- The folder is about 220 MB because it carries a full Java runtime; a trimmed runtime
  (`jlink` with only the modules in use) can shrink it later.
- An app image has no Start menu entry or uninstaller; an installer needs WiX and can be
  added to the release job when wanted.
- The tray menu follows the Windows language, while the page follows the language chosen
  in it.
- The tray itself is not covered by automated tests; starting, single instance, port
  choice and page fallback are.
