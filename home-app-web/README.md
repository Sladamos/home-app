# home-app-web

Angular client of Home App. Standalone components, signals, own controls on top of
Angular CDK (no component library), Polish and English from day one.

## Requirements

- Node.js from `.nvmrc` (24.15 or newer, required by Angular 22)
- The backend on `http://localhost:8080` for anything that calls `/api`

## Commands

| Command          | What it does                                                     |
| ---------------- | ---------------------------------------------------------------- |
| `npm start`      | Dev server on `http://localhost:4200`, `/api` proxied to backend |
| `npm test`       | Unit tests (Vitest)                                              |
| `npm run lint`   | ESLint and the check that templates have no hard-coded text      |
| `npm run format` | Prettier                                                         |
| `npm run verify` | Everything CI runs: format check, lint, tests, production build  |

## Translations

All visible text lives in `public/i18n/pl.json` and `public/i18n/en.json` (ADR-0012).
Templates use the `*transloco` directive; `npm run check:text` fails on any letter
written directly in a template or in `aria-label`, `title`, `placeholder` or `alt`.
A unit test fails when the two files do not have the same keys.

The language follows the browser (Polish when unknown) until the user picks one in
the header; the choice and the dark or light theme are remembered in local storage.
