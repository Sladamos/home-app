# 0043. Updates that survive a running HomeApp and a power cut

- Status: Accepted
- Date: 2026-12-22

## Context

On the girlfriend's computer HomeApp stopped starting with "unable to access jarfile". The program folder had no launcher jar, and no log was written.

Two causes were reproduced on clean Windows runners:

1. The installer jpackage makes removes the old version (`RemoveExistingProducts`) before Windows looks for files in use. When HomeApp still runs, from the tray and without a window, Windows cannot close it and schedules its files for deletion at the next restart. The new files have the same names, so they are not copied again. After the restart the folder is empty.
2. When the computer goes off while the installer copies files, the folder is left without the launcher jar and the libraries. Windows no longer lists HomeApp as installed, so there is nothing to repair from the settings. Running the installer again fixes it.

## Considered options

For a running HomeApp:

1. Rely on the updater, which closes HomeApp before it starts the installer.
2. Let the installer itself close HomeApp before it removes the old version.

For an update cut off in the middle:

1. Do nothing: the user runs the installer again.
2. Before installing, ask Windows to run the update script again at the next sign-in (`RunOnce`), and check the files after installing.
3. A helper that checks the installation at every sign-in.

## Decision

Option 2 in both cases.

- The MSI gets a custom action that closes `HomeApp.exe` (`taskkill /F /T`) before `RemoveExistingProducts`. The action is put into jpackage's own `main.wxs`, which the build extracts from the JDK that builds it.
- The update script adds `HomeAppUpdate` under `HKCU\...\RunOnce` before anything else. It waits for this HomeApp process by its id and image name, so a program that got the same id after a restart does not hold the update.
- After `msiexec` the script checks `HomeApp.cfg`, the jars in `app` and `app\lib` and `runtime\bin\java.dll`. A failed or incomplete installation is tried once more. Then the script installs the kept installer of the version that worked, if there is one. Code 1602 (cancelled by the user) is not repeated.
- The script writes how it ended to `update-result.txt` and keeps logs (`install-update.log`, `install-back.log`) in the updates folder. The next start shows a tray warning when the update failed or was cancelled.
- Only the installer of the running version stays in the updates folder. Every other installer is removed once the new version has started, also a newer one left after going back. During an update the previous installer is still there, so the script can go back to it.
- The mark is removed once HomeApp is complete. It stays only when HomeApp is still broken, so the next sign-in tries again.
- Every release runs `check-installer-update.ps1` on a clean Windows runner. It updates 2.0.3 and the previous release, with HomeApp running and closed. It cuts an update off during `InstallFiles` and signs in again. It gives the updater a broken installer, stops HomeApp hard and starts it with ports 80 and 41810 taken. The release stops when any case breaks HomeApp.

## Consequences

### Positive

- Updating with HomeApp open no longer removes its files at the next restart.
- A power cut during an update from HomeApp ends with a working HomeApp after the next sign-in.
- The cases that broke HomeApp are checked on the real installer before every release.

### Negative

- The installer closes HomeApp without asking, so unsaved input in an open page is lost. The updater already closed it the same way.
- An installer started by hand and cut off in the middle is not protected, because HomeApp did not start it. Running the installer again fixes it.
- The release takes several minutes longer.
- After the new version has started once, "Go back to the previous version" has no installer to go back to. The updates folder holds about 150 MB instead of 300 MB.
