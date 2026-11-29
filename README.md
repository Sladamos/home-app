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

## Tech stack

Java 21, Spring Boot 4, Spring Data JPA, H2 / PostgreSQL, Maven.
Web client in Angular (in progress). Distributed as a self-contained Windows executable.

## Build

```bash
./mvnw -Pall verify
```

## Architecture

Architecture decisions are recorded in [`docs/adr`](docs/adr/README.md).
