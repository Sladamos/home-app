# 0017. Per-user installer and updates that ask first

- Status: Accepted
- Date: 2026-12-04

## Context

HomeApp was shared as a zip to unpack anywhere. Updating meant downloading a new zip by hand,
and a second person had to copy cloud configuration files into `%LOCALAPPDATA%\HomeApp\config`
without help. The owner wants a real installer, a new version replacing the old one, the
application offering updates itself (asking, never silently) and a first-start choice between
a library on this computer and one in the cloud. Distribution stays free (no code signing).

## Decision

- The release builds `HomeApp-X.Y.Z.msi` with `jpackage --type msi` (WiX Toolset 3.14,
  downloaded on the runner and checked against its SHA-256) next to the zip.
- The installer is per-user (`--win-per-user-install`, no administrator rights), installs into
  `%LOCALAPPDATA%\HomeApp Program` (never into `%LOCALAPPDATA%\HomeApp`, which holds the
  library; a nested folder such as `Programs\HomeApp` fails the WiX check ICE64 for per-user
  installs), has no folder choice and keeps one upgrade code, so a newer MSI replaces the older
  version while the data stays.
- An installed HomeApp (the launcher knows its version from `jpackage.app-version`) asks the
  GitHub API for the latest release after it starts, and on request from the tray menu. A
  newer release with an `.msi` is offered in a window; nothing happens without **Install**.
- The downloaded installer is used only when its SHA-256 equals the `digest` GitHub publishes
  for the asset. A small script waits until HomeApp has closed, runs
  `msiexec /i … /passive /norestart` and starts the installed HomeApp again.
- On a computer without `HomeApp\config` and `HomeApp\data` a first-start window asks where
  the library lives: local, chosen configuration files, or Supabase settings typed in. Nothing
  is saved until the database and the cover storage answer.
- The installer and the downloads are not signed; SmartScreen asks once per downloaded file.

## Consequences

### Positive
- One click updates HomeApp; the person decides when.
- A second person sets up the shared cloud library without editing files.
- No costs.

### Negative / trade-offs
- SmartScreen shows "Windows protected your PC" for the unsigned installer.
- Updates depend on GitHub being reachable; without it HomeApp keeps working as it is.
- The update trusts the GitHub release of this repository; anyone able to publish a release
  there could ship code to every installation.
