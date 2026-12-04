# 0017. Installer into Program Files and updates that ask first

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
- The installer installs for the whole computer into `C:\Program Files\HomeApp`, where
  Windows programs belong (the owner rejected a per-user install under `%LOCALAPPDATA%`).
  The library, covers, settings and logs stay per person in `%LOCALAPPDATA%\HomeApp`. It has
  no folder choice and keeps one upgrade code, so a newer MSI replaces the older
  version while the data stays.
- An installed HomeApp (the launcher knows its version from `jpackage.app-version`) asks the
  GitHub API for the latest release after it starts, and on request from the tray menu. A
  newer release with an `.msi` is offered in a window; nothing happens without **Install**.
- Test builds (`0.0.N`, from any branch) can be published as GitHub pre-releases. An installed
  test build looks at all releases and offers the newest one with an installer, so the whole
  update can be tried before a real release; real versions ask only for the latest release.
- Before installing, HomeApp checks with Windows (`Get-AuthenticodeSignature`) that the downloaded
  installer has a valid signature by the HomeApp certificate (pinned thumbprint). The SHA-256
  from GitHub only proves the download is complete: it comes from the same place as the file,
  so a taken-over GitHub account could publish both. An installer signed by anyone else, not
  signed, changed or signed by a certificate the computer does not trust is deleted and not run.
- After the download HomeApp asks once more (**Install now**). That click puts HomeApp in front,
  so it may call `AllowSetForegroundWindow` (through JNA) before closing; otherwise Windows keeps
  the administrator prompt of the installer, started by a hidden script, flashing in the taskbar.
- The downloaded installer is used only when its SHA-256 equals the `digest` GitHub publishes
  for the asset. A small script waits until HomeApp has closed, runs
  `msiexec /i … /passive /norestart` and starts the installed HomeApp again.
- On a computer without `HomeApp\config` and `HomeApp\data` a first-start window asks where
  the library lives: local, chosen configuration files, or Supabase settings typed in. Nothing
  is saved until the database and the cover storage answer.
- The installer is signed with a self-signed code signing certificate "Sladamos" (end entity,
  code signing only, 10 years). Its private key is only in the repository secrets; the public
  part is in `docs/signing`. Each computer trusts it once (Root and TrustedPublisher), so the
  administrator prompt names HomeApp and its publisher. Without that, Windows shows an unknown
  publisher; a paid certificate is not needed for two home computers.

## Consequences

### Positive
- One click updates HomeApp; the person decides when.
- The program sits in Program Files and cannot be changed by a normal user account.
- A second person sets up the shared cloud library without editing files.
- No costs.

### Negative / trade-offs
- SmartScreen still shows "Windows protected your PC" for an installer downloaded in a browser;
  updates downloaded by HomeApp do not carry the download mark.
- Anyone who can read the repository secrets can sign code that the trusting computers accept
  as "Sladamos"; a leaked key means a new certificate and trusting it again.
- Installing and every update ask for administrator rights (UAC).
- The class data archive in the program folder cannot be rewritten by HomeApp; when it does
  not match, HomeApp starts without it (slower, still correct).
- Updates depend on GitHub being reachable; without it HomeApp keeps working as it is.
- The update trusts the GitHub release of this repository; anyone able to publish a release
  there could ship code to every installation.
