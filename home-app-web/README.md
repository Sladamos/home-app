# home-app-web

Angular client of Home App. Standalone components, signals, OnPush, own controls on top of
Angular CDK (no component library), Polish and English from day one.

## Requirements

- Node.js from `.nvmrc` (24.15 or newer, required by Angular 22)
- The backend on `http://localhost:8080` for anything that calls `/api`
- For acceptance tests: JDK 21 in `JAVA_HOME` and the module jars built with
  `./mvnw -Pall -DskipTests package -pl home-app-books,home-app-finance,home-app-organizer,home-app-sport -am`

## Commands

| Command                | What it does                                                         |
| ---------------------- | -------------------------------------------------------------------- |
| `npm start`            | Dev server on `http://localhost:4200`, `/api` proxied to the backend |
| `npm test`             | Unit tests (Vitest)                                                  |
| `npm run lint`         | ESLint, hard-coded text check, backend message keys check            |
| `npm run generate:api` | Regenerates `src/app/api` of every module from its `openapi` file    |
| `npm run e2e`          | Acceptance tests in Chromium against the real backend (ADR-0013)     |
| `npm run format`       | Prettier                                                             |
| `npm run verify`       | What CI runs: format, lint, API types up to date, tests, build       |

## Structure

| Folder                 | Contents                                                            |
| ---------------------- | ------------------------------------------------------------------- |
| `src/app/api`          | Types generated from the OpenAPI contract; never edited by hand     |
| `src/app/core`         | Language, theme, confirm dialog, toast, clock, header tools slot    |
| `src/app/shell`        | Header with the language and theme switches                         |
| `src/app/books`        | Library: layout with shelves, shelf page, trash page, backup        |
| `src/app/books/dialog` | Book window: details, edit form, new book, date picker, draft rules |
| `src/styles/books.css` | Library styles taken from the approved "Grzbiet" mockup             |
| `e2e`                  | Playwright scenarios and the backend launcher                       |

The book window keeps one draft for details and the edit form. Nothing is sent until
Save; leaving the book with unsaved changes asks first and lists them. Copy changes
offer only the moves the library allows (for example a lent book can only come back
to the shelf); the person and date of the current state can always be corrected.

## Translations

All visible text lives in `public/i18n/pl.json` and `public/i18n/en.json` (ADR-0012).
Backend `messageKey` values (`book.*`) are translated as they are; library texts use
`books.*`. Checks that fail the build:

- `npm run check:text`: a letter written directly in a template or in `aria-label`,
  `title`, `placeholder` or `alt`;
- `npm run check:messages`: a `book.*` key in the backend sources without Polish or
  English text;
- a unit test: the two files do not have the same keys.

The language follows the browser (Polish when unknown) until the user picks one in
the header; the choice and the dark or light theme are remembered in local storage.
