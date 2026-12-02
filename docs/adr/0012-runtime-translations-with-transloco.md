# 0012. Runtime translations with Transloco

- Status: Accepted
- Date: 2026-12-01

## Context

The old desktop application was available in Polish and English. The new
Angular client (ADR-0005) must be too, and the user switches the language in
the header next to the dark and light theme.

The backend answers errors with a `ProblemDetail` carrying a `messageKey`
such as `book.validation.title`. The text for that key belongs to the client,
in the language the user chose.

## Decision drivers

- Switch the language without reloading the page or losing a half-edited form.
- One build, served by Spring Boot inside the desktop package later.
- Translation keys shared with the backend's `messageKey`.
- Missing translations must fail the build, not show up in production.

## Considered options

1. Angular built-in i18n (`$localize`): one build per language, switching means
   loading another build.
2. Transloco: one build, JSON files loaded at runtime, language switched live.
3. ngx-translate: similar to Transloco, less active, weaker signal support.

## Decision

We use option 2.

- Translations live in `public/i18n/pl.json` and `public/i18n/en.json`, nested
  by feature (`app.*`, `language.*`, `book.*`). Backend message keys are used
  as they are.
- Polish is the default. The first visit follows the browser language; a
  language picked in the header is remembered.
- Templates never contain visible text. `npm run check:text` fails on letters
  in templates and in `aria-label`, `title`, `placeholder` and `alt`; a unit
  test fails when the two files do not have the same keys.
- Dates and numbers are formatted with `Intl` in the current language.

## Consequences

### Positive
- The language changes instantly, keeping the state of the page.
- One build for every language.
- Untranslated text is caught by CI.

### Negative / trade-offs
- Translations are loaded over HTTP at start-up (small JSON files).
- Keys are strings; a typo is caught by the completeness test only when the
  key is missing from both files.

### Follow-ups
- Stage 7.5: move the old `books-messages_*.properties` texts and add a test
  that every `messageKey` thrown by the backend has both translations.
