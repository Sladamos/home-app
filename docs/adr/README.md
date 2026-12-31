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

## When to write an ADR

Only for decisions that are hard to reverse or shape the whole system:
module boundaries, architecture style, persistence and migration strategy,
frameworks and the client technology. Conventions and implementation details
(error format, file layout, configuration) live in the code and in `PLAN.md`.

## Index

| ADR | Title | Status |
|-----|-------|--------|
| [0001](0001-record-architecture-decisions.md) | Record architecture decisions | Accepted |
| [0002](0002-modular-monolith-with-spring-modulith.md) | Modular monolith with Spring Modulith | Accepted |
| [0003](0003-ports-and-adapters-inside-modules.md) | Ports and adapters inside modules | Accepted |
| [0004](0004-schema-migrations-with-flyway.md) | Schema migrations with Flyway on H2 and PostgreSQL | Accepted |
| [0005](0005-angular-web-client-with-generated-api-client.md) | Angular web client with an API client generated from OpenAPI | Accepted |
| [0006](0006-per-module-migration-history.md) | Per-module migration history | Accepted |
| [0007](0007-squash-merge-pull-requests.md) | Squash merge of pull requests into main | Accepted |
| [0008](0008-no-static-methods-and-no-instanceof.md) | No static methods and no instanceof | Accepted |
| [0009](0009-cover-images-in-object-storage.md) | Cover images in object storage | Accepted |
| [0010](0010-code-first-openapi-contract.md) | Code-first OpenAPI contract kept in the repository | Accepted |
| [0011](0011-shelf-paging-in-application-layer.md) | Shelf paging, search and sorting in the application layer | Accepted |
| [0012](0012-runtime-translations-with-transloco.md) | Runtime translations with Transloco | Accepted |
| [0013](0013-acceptance-tests-against-real-backend.md) | Acceptance tests in a browser against the real backend | Accepted |
| [0014](0014-acceptance-tests-check-behaviour-not-looks.md) | Acceptance tests check behaviour, not looks | Accepted |
| [0015](0015-cloud-credentials-outside-the-application.md) | Cloud credentials outside the application | Accepted |
| [0016](0016-desktop-app-as-one-process-with-tray.md) | Desktop app as one process with a tray icon | Accepted |
| [0017](0017-installer-into-program-files-and-updates-that-ask.md) | Installer into Program Files and updates that ask first | Accepted |
| [0018](0018-phone-scanner-through-supabase.md) | Phone scanner that passes barcodes through Supabase | Accepted |
| [0019](0019-core-and-modules-loaded-from-folders.md) | HomeApp core and modules loaded from folders | Accepted |
| [0020](0020-module-updates-signed-packages.md) | Module updates from signed packages | Accepted |
| [0021](0021-choosing-modules.md) | Choosing modules | Accepted |
| [0022](0022-moving-1-8-installations-to-2-0.md) | Moving 1.8.x installations to 2.0 | Accepted |
| [0023](0023-finance-module-and-its-migrations.md) | Finance module and its migrations | Accepted |
| [0024](0024-finance-data-and-operations.md) | Finance data: accounts, operations and kinds of expenses | Accepted |
| [0025](0025-debts-as-operations.md) | Debts as operations with their settlements | Accepted |
| [0026](0026-money-assigned-to-a-purpose.md) | Money assigned to a purpose | Accepted |
| [0027](0027-returned-goods-recurring-expenses-and-goals.md) | Returned goods, recurring expenses and goals | Accepted |
| [0028](0028-phones-connected-for-good.md) | Phones connected for good | Accepted |
| [0029](0029-scans-wait-for-the-computer.md) | Scans wait for the computer | Accepted |
| [0030](0030-expenses-written-on-the-phone.md) | Expenses written on the phone | Accepted |
| [0031](0031-recurring-operations-wait-for-a-check.md) | Recurring operations wait for a check | Accepted |
| [0032](0032-organizer-module-tasks-and-reminders.md) | Organizer module: tasks and reminders | Accepted |
| [0033](0033-organizer-on-the-phone.md) | Organizer on the phone | Accepted |
| [0034](0034-warranties-with-proofs-of-purchase.md) | Warranties with proofs of purchase | Accepted |
| [0035](0035-modules-and-whole-backup-in-the-settings.md) | Modules and the backup of everything in the settings | Accepted |
| [0036](0036-sticky-notes-and-task-details-from-the-phone.md) | Sticky notes and task details from the phone | Accepted |
| [0037](0037-equipment-and-manuals-kept-on-the-computer.md) | Equipment and manuals kept on the computer | Accepted |
| [0038](0038-notes-as-block-documents-that-save-themselves.md) | Notes as block documents that save themselves | Accepted |
| [0039](0039-reminders-by-the-clock-with-quiet-hours.md) | Reminders by the clock with quiet hours | Accepted |
| [0040](0040-drawings-as-files-and-printing-notes.md) | Drawings as files and printing notes to PDF | Accepted |
| [0041](0041-lists-with-items-changed-one-by-one.md) | Lists with items changed one by one | Accepted |
| [0043](0043-updates-that-survive-a-running-homeapp-and-a-power-cut.md) | Updates that survive a running HomeApp and a power cut | Accepted |
| [0044](0044-one-set-of-architecture-rules-for-every-part.md) | One set of architecture rules for every part | Accepted |
| [0045](0045-release-waves-with-a-brake.md) | Release waves with a brake | Accepted |
| [0046](0046-a-broken-module-does-not-stop-homeapp.md) | A broken module does not stop HomeApp | Accepted |
| [0047](0047-sport-module-with-tracks-as-gpx-files.md) | Sport module with tracks kept as GPX files | Accepted |
| [0048](0048-guests-of-chosen-modules.md) | Guests of chosen modules | Accepted |
| [0049](0049-trips-in-the-owners-database.md) | Trips in the owner's database | Accepted |
