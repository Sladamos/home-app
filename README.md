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
| `home-app-web` | Angular client: the library shelf, book window, trash and backup ([README](home-app-web/README.md)) |

## Tech stack

Java 21, Spring Boot 4, Spring Data JPA, H2 / PostgreSQL, Maven.
Web client in Angular 22 with Angular CDK, Polish and English. Distributed as a self-contained Windows executable.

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

## Configuration

Settings that differ per person, including cloud credentials, live outside the application in
`%LOCALAPPDATA%\HomeApp\config\` (ADR-0015). For the cloud profile create
`application-cloud-eu.properties` there with the database URL, user and password and the S3
cover storage settings, then start with `--spring.profiles.active=cloud-eu`. Files named
`application-cloud*.properties` are never packaged into a jar.

## Architecture

Architecture decisions are recorded in [`docs/adr`](docs/adr/README.md).
