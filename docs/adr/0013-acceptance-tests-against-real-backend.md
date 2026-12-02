# 0013. Acceptance tests in a browser against the real backend

- Status: Accepted
- Date: 2026-12-01

## Context

The web client (ADR-0005) talks to the books API (ADR-0010). Unit tests cover
the client logic with a fake HTTP layer and the backend has its own controller
tests, but nothing checks that a person can actually add a book, lend it, move
it to the trash or switch the language with both halves running together.

## Decision drivers

- Catch a broken flow before merge, not after installing the app.
- Test what the user sees: texts, buttons and dialogs, in Polish.
- No extra infrastructure in CI and no shared test database.
- Fast enough to run on every pull request.

## Considered options

1. Playwright against the real Spring Boot jar on an in-memory H2 database.
2. Playwright against a mocked API (recorded responses).
3. Cypress.

## Decision

We use option 1.

- `npm run e2e` starts the books backend (`home-app-books-1.0-exec.jar`) on
  port 8090 with an in-memory database and local cover storage, and the
  Angular dev server on port 4300 with `/api` proxied to it.
- Scenarios live in `home-app-web/e2e` and are written from the user's side:
  adding, validation, saving the book window, lending and correcting the
  borrower, reading dates, leaving with unsaved changes, editing, duplicating,
  trash with undo and emptying, paging, filtering, sorting, language, theme
  and backup round trip. They check behaviour only (ADR-0014).
- Each test creates its own books with unique titles through the API and
  searches for them, so tests do not depend on each other or on order.
- CI runs them in a separate required job `e2e` on Chromium; a failure uploads
  the Playwright report with traces.

## Consequences

### Positive
- Real requests, real validation and real database rules are exercised.
- The tests double as a readable list of what the library can do.

### Negative / trade-offs
- The job needs a JDK, Node and a browser, so it takes a few minutes.
- H2 in PostgreSQL mode is not PostgreSQL; database-specific behaviour stays
  covered by the Testcontainers tests in the backend.

### Follow-ups
- Run the same scenarios against the packaged desktop executable (stage 9).
