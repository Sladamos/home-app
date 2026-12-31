# HomeApp

Personal home management application built as a modular monolith.
Each functional area is an independent module that can be enabled per user.

## Modules

| Module | Description |
|---|---|
| `home-app-books` | Home library: books, reading status, lending, covers |
| `home-app-activity` | Sport activities (swimming) |
| `home-app-common` | Shared utilities |
| `home-app-backend` | Spring Boot application assembling all modules |
| `home-app-launcher` | Desktop app: books with the web client in one process, tray icon, single instance (ADR-0016) |
| `home-app-web` | Angular client: the library shelf, book window, trash and backup ([README](home-app-web/README.md)) |
| `home-app-scanner` | Android app that scans book barcodes and passes them to HomeApp through Supabase (ADR-0018, ADR-0028) |

## Tech stack

Java 21, Spring Boot 4, Spring Data JPA, H2 / PostgreSQL, Maven.
Web client in Angular 22 with Angular CDK, Polish and English. Distributed as a self-contained Windows executable.
Phone scanner in Kotlin with Jetpack Compose, CameraX and ML Kit, built with Gradle.

## Build

```bash
./mvnw -Pall verify
cd home-app-web && npm ci && npm run verify
```

Acceptance tests start the books backend on an in-memory database and the web client,
then drive them in Chromium:

```bash
./mvnw -Pall -DskipTests package -pl home-app-books -am
cd home-app-web && npx playwright install chromium && npm run e2e
```

## Desktop app

```bash
./mvnw -Plauncher,desktop package -DskipTests
```

builds the web client, packs it with the books backend into one jar and turns it into
`home-app-launcher/target/desktop/HomeApp/HomeApp.exe` with its own Java runtime (no
installation needed, the folder can be copied anywhere). The build starts the app once to
prepare a class data archive that halves the start time. Starting it shows a splash window
and then opens the library in the
browser at `http://localhost:41810/` (another free port if that one is taken) and puts a
hamster in the system tray: click it to open the library again, or choose "Close HomeApp" to
stop it cleanly (a tray balloon explains this on every start). Starting it a second time only opens the browser. Data, covers, backups and
logs stay in `%LOCALAPPDATA%`.

To release a new version, open **Actions → Release → Run workflow** on GitHub, keep the
branch `main`, pick what changed and type the version (for example `1.2.0`). The two apps are
released separately, each with its own version:

| App | Tag | Files |
| --- | --- | --- |
| `core-pc` – HomeApp on the computer | `core-pc-vX.Y.Z` | `HomeApp-X.Y.Z.msi`, `HomeApp-X.Y.Z-windows.zip` |
| `books-pc` – the library module | `books-pc-vX.Y.Z` | `HomeApp-books-X.Y.Z.zip` and its signature |
| `finance-pc` – the finance module | `finance-pc-vX.Y.Z` | `HomeApp-finance-X.Y.Z.zip` and its signature |
| `organizer-pc` – the organizer module | `organizer-pc-vX.Y.Z` | `HomeApp-organizer-X.Y.Z.zip` and its signature |
| `sport-pc` – the sport module | `sport-pc-vX.Y.Z` | `HomeApp-sport-X.Y.Z.zip` and its signature |
| `trips-pc` – the trips module | `trips-pc-vX.Y.Z` | `HomeApp-trips-X.Y.Z.zip` and its signature |
| `phone` – HomeApp on the phone (formerly `books-mobile`) | `phone-vX.Y.Z` | `HomeApp-Android-X.Y.Z.apk` |
| `both` | `vX.Y.Z` | all of the above |

The computer app only offers releases with an installer and the phone app only releases with an
APK, so releasing one app never offers the other one an update. The workflow refuses a malformed
version, a branch other than `main`, a version that is already released and an app that has not
changed since its last release (the phone app is `home-app-scanner`, the computer app is everything
else). Release notes come from the merged pull requests. Running it with an empty version makes a test build `0.0.N` whose files are kept
as a workflow artifact; with **Publish a test build** ticked it is also published as a
pre-release from any branch. Installed test builds update to the newest release or pre-release
with an installer; installed real versions see real releases only.
Pushing one of these tags by hand still works the same way.

### Installing and updating

`HomeApp-X.Y.Z.msi` installs HomeApp into `C:\Program Files\HomeApp` (Windows asks for
administrator rights), with a shortcut in the Start menu. A newer installer replaces the older version; the library, covers and settings in
`%LOCALAPPDATA%\HomeApp` stay. Uninstall it from **Settings → Apps**. The installer is not signed,
so Windows SmartScreen asks once: choose **More info → Run anyway**.

The installer is signed with HomeApp's own certificate (`docs/signing/HomeApp-Sladamos.cer`,
publisher "Sladamos"). Trust it once on each computer, in PowerShell run as administrator from
the repository folder, so that Windows asks for permission in a blue window naming HomeApp and
its publisher instead of a yellow one with a file path:

```powershell
Import-Certificate -FilePath docs\signing\HomeApp-Sladamos.cer -CertStoreLocation Cert:\LocalMachine\Root
Import-Certificate -FilePath docs\signing\HomeApp-Sladamos.cer -CertStoreLocation Cert:\LocalMachine\TrustedPublisher
```

The certificate signs code only and cannot issue other certificates; its private key lives only
in the repository secrets `CODE_SIGNING_PFX` and `CODE_SIGNING_PASSWORD`.

On the first start on a computer without HomeApp the hamster asks where the library should
live: on this computer, or in the cloud by choosing ready configuration files or typing the
Supabase settings. It checks the database and the cover storage before it saves anything.

An installed HomeApp asks GitHub for the latest release after it starts (nothing about the
person is sent). When a newer version exists it asks before doing anything; on **Install** it
downloads the installer, checks its SHA-256 against the one GitHub publishes and that it is signed by the HomeApp
certificate (an installer signed by anyone else is deleted and not run). On **Install now** it
lets the installer come to the front, closes itself, runs the installer and starts the new version. The hamster menu has **Check for updates** too.
Building the installer locally needs WiX Toolset 3.14 on the `PATH` and
`-Ddesktop.installer.skip=false`.

## Configuration

Settings that differ per person, including cloud credentials, live outside the application in
`%LOCALAPPDATA%\HomeApp\config\` (ADR-0015). For the cloud profile create
`application-cloud-eu.properties` there with the database URL, user and password and the S3
cover storage settings, then start with `--spring.profiles.active=cloud-eu`, or put `spring.profiles.active=cloud-eu`
in `application.properties` in the same folder so the desktop app uses it too. Files named
`application-cloud*.properties` are never packaged into a jar.

### Phone scanner

The phone scanner needs the cloud library. Add to `application-cloud-eu.properties`:

```properties
books.scanner.relay=supabase
books.scanner.project-url=https://<project>.supabase.co
books.scanner.publishable-key=<publishable key from Supabase: Project Settings > API Keys>
```

The publishable key is meant to be public. Every table has row level security, so the key can only
call the functions made for connected phones (ADR-0028, ADR-0029, ADR-0030). Build the Android app with
`cd home-app-scanner && ./gradlew assembleDebug`; releases attach a signed `HomeApp-Android-X.Y.Z.apk`.
The phone app checks the newest GitHub release with an APK when it opens and once a day in the background, shows a
notification for a newer version and installs it after a SHA-256 check of the download; Android asks to confirm.

## Architecture

Architecture decisions are recorded in [`docs/adr`](docs/adr/README.md).
