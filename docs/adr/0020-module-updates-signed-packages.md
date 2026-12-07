# 0020. Module updates from signed packages

- Status: Accepted
- Date: 2026-12-07

## Context

ADR-0019 loads modules from folders. Each module has its own releases (`<id>-v<version>` tags), so the desktop app has to find, download and switch to a newer module without reinstalling the core, and the owner wants to see what is new in plain words.

## Decision

- The launcher looks for updates only for the modules that are installed. The core keeps its MSI updater and is offered first.
- A module release carries `HomeApp-<id>-<v>.zip` (GitHub SHA-256 digest), `HomeApp-<id>-<v>.zip.sig` (SHA256withRSA by the HomeApp code-signing key) and an optional `-changes.json`. The launcher checks both the digest and the signature against the certificate bundled with it (thumbprint checked) and refuses a package that fails either. The release workflow refuses to publish an unsigned module.
- A package is unpacked into `<version>.partial` and moved into place in one step, marked `untried`. The next start loads it; once HomeApp starts, the mark is removed. If the start fails while the mark is there, the user can go back: the folder becomes `<version>.rejected`, the version is put off and HomeApp starts again with the previous version. Two versions per module are kept.
- "Później" puts off that exact version until a newer one appears; checking from the hamster menu always shows it.
- Release notes come from `changes/<module>/*.md` (`changes/core/` for the core). The update window lists them; after an update the hamster bubble shows them once.

## Consequences

- Module updates need no administrator rights and no installer.
- Unpacking and switching versions is atomic, so a broken download never replaces a working module.
- The signing key stays a GitHub secret; without it no module release is published.
