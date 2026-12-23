# 0044. One set of architecture rules for every part

- Status: Accepted
- Date: 2026-12-23

## Context

The books, finance and organizer modules each had their own copy of `ArchitectureTest`. The copies had drifted apart: only organizer checked the number of arguments, and books did not check that it stays away from the other modules. The launcher, core and common had no architecture tests at all, although the launcher holds the update code that broke HomeApp in December 2026. Nothing checked that a migration keeps the previous release working, although every part can go back one version.

## Decision drivers

- A rule added once applies to every part, including a new module.
- A module can be left out or stepped back alone, so it may not depend on another module.
- Going back one version needs a database the previous release can still use.

## Considered options

1. Keep a copy of the rules in every module and add the missing ones by hand.
2. One `home-app-architecture` module with the rules, used by every part in its tests.

## Decision

Option 2. `HomeAppRules` holds the shared ArchUnit rules and every part runs them with `ArchTests.in(HomeAppRules.class)`:

- no inheritance, abstract classes, default methods, static methods or package-private members;
- the layers domain → application → api and infrastructure;
- at most two arguments, except controller methods and methods that override a library method (a servlet filter, a Swing border);
- `@Service` classes end with `Service`; `@RestController` classes end with `Controller` and live in `api`; Spring Data repositories end with `Repository` and live in `infrastructure`;
- a controller does not reach a repository or the infrastructure. It may still name domain values such as `BookId`.

Two rules take the part as an argument:

- `ModuleBoundary`: a part uses only its own classes, core and common. The launcher may also use `com.sladamos.HomeApp`.
- `ApiPrefix`: every controller of a part serves under its address, such as `/api/books` or `/api/core`.

`SafeMigrations` reads a part's SQL migrations and refuses `DROP COLUMN`, `DROP TABLE` and `RENAME`. A removal goes in two releases: first stop using the column, then remove it (expand and contract). The four migrations released before the rule are listed by name. A listed migration that no longer exists fails the test, so the list cannot grow stale.

In the web app, `no-restricted-imports` keeps every project to its own files and `@home-app/shell`, and the shell to itself. The module list comes from the `projects` folder, so a new module is covered without changing the config. `npm run check:borders` checks the rule itself.

## Consequences

### Positive

- The launcher, core and common keep the same rules as the modules.
- A new module gets every rule by adding one test class.
- A migration that would break going back one version stops the build.

### Negative / trade-offs

- 25 methods with three or more arguments now take a record, and six helper classes were renamed to end with `Service`.
- Java migrations (`V4__…java` and others in books) are not read by `SafeMigrations`.
- Adding a `NOT NULL` column without a default also breaks the previous release, and the rule does not catch it.
- The old activity prototype (`home-app-activity`) is not covered; the Sport module will replace it.

### Follow-ups

- Moving the creation of domain ids from controllers to mappers (about 130 places in 41 controllers) was left out on purpose.
