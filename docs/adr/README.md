# Architecture Decision Records

We record every significant architectural decision as an ADR
(format based on [MADR](https://adr.github.io/madr/)).

## Process

1. Copy `template.md` to `NNNN-short-title.md` (next free number).
2. Open it with status **Proposed** in a pull request.
3. Review: challenge the context, the options and the consequences. Changes are made in the same PR.
4. On merge the status becomes **Accepted**.
5. ADRs are immutable once accepted. A changed decision gets a new ADR that
   **supersedes** the old one; the old one is marked `Superseded by ADR-XXXX`.

## Index

| ADR | Title | Status |
|-----|-------|--------|
| [0001](0001-record-architecture-decisions.md) | Record architecture decisions | Proposed |
| [0002](0002-modular-monolith-with-spring-modulith.md) | Modular monolith with Spring Modulith | Proposed |
| [0003](0003-ports-and-adapters-inside-modules.md) | Ports and adapters inside modules | Proposed |
| [0004](0004-drop-lombok.md) | Drop Lombok | Proposed |
| [0005](0005-schema-migrations-with-flyway.md) | Schema migrations with Flyway on H2 and PostgreSQL | Proposed |
| [0006](0006-store-book-covers-outside-database.md) | Store book covers outside the database | Proposed |
| [0007](0007-problem-details-error-contract.md) | REST error contract based on Problem Details (RFC 9457) | Proposed |
| [0008](0008-angular-web-client-with-generated-api-client.md) | Angular web client with an API client generated from OpenAPI | Proposed |
| [0009](0009-retire-javafx-clients.md) | Retire the JavaFX desktop clients | Proposed |
| [0010](0010-zero-cost-distribution-as-windows-executable.md) | Zero-cost distribution as a self-contained Windows executable | Proposed |
| [0011](0011-database-credentials-in-local-user-config.md) | Shared database credentials in local user configuration | Proposed |
