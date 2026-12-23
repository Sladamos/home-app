# 0045. Release waves with a brake

- Status: Accepted
- Date: 2026-12-23

## Context

Every release reached both HomeApp computers at the next start. In December 2026 an update broke HomeApp on the second computer before anyone noticed. The owner wants new releases first and the other computer to get them later, without HomeApp sending anything about its computer anywhere.

## Decision drivers

- The second computer needs no setting; the owner's computer opts in once.
- Asking for updates by hand still shows the newest release at once.
- A bad release can be stopped before the second computer gets it.
- Nothing leaves the computer: no health signal, no telemetry.

## Considered options

1. Rings decided by a signal from the first computer (canary with health checks).
2. A wait after publication read from a local file, plus a manual brake on GitHub.

## Decision

Option 2.

- `GitHubAssets` reads `published_at` for the HomeApp and module releases. A release without it counts as published long ago.
- `ReleaseWave` holds a release until its wait after publication is over. `ReleaseWaveReader` reads `wait-days` from `%LOCALAPPDATA%\HomeApp\config\updates.properties`. Without the file, or with a value that is not a non-negative number, the wait is 2 days. The setup wizard never writes this file, so running it again keeps the entry.
- `UpdatePriority` applies the wave only to the offer HomeApp makes on its own after starting. "Check for updates" in the tray shows every newer release, as before. A wave holds each part on its own: a module that is out long enough is offered while a fresh HomeApp release still waits.
- The brake is the workflow "Stop or resume a release". It marks a computer release as a pre-release, which installed HomeApps already skip, and turns it back. The newest release that is not stopped is offered instead.

The owner's computer has `wait-days=0`.

## Consequences

### Positive

- The owner meets a broken release up to 2 days before the second computer does.
- The brake needs no new code in HomeApp, so it also works for HomeApp 2.6.0 and older.

### Negative / trade-offs

- HomeApp 2.6.0 and older do not wait, so they are offered the release that brings the wave at once.
- The wave only helps when the owner starts HomeApp within the 2 days.
- A stopped release is still offered to test builds, which read pre-releases.
- Phone releases cannot be stopped this way.
