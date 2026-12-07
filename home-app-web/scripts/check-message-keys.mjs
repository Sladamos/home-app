import { readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

const BACKEND_SOURCES = fileURLToPath(
  new URL('../../home-app-books/src/main/java/', import.meta.url),
);
const TRANSLATIONS = fileURLToPath(new URL('../projects/books/public/i18n/', import.meta.url));
const MESSAGE_KEY = /"(book\.[A-Za-z.]+)"/g;
const LANGUAGES = ['pl', 'en'];

function javaFilesIn(folder) {
  return readdirSync(folder, { withFileTypes: true }).flatMap((entry) => {
    const path = join(folder, entry.name);
    if (entry.isDirectory()) {
      return javaFilesIn(path);
    }
    return path.endsWith('.java') ? [path] : [];
  });
}

function textOf(translation, key) {
  return key.split('.').reduce((node, part) => (node ? node[part] : undefined), translation);
}

const backendKeys = new Set(
  javaFilesIn(BACKEND_SOURCES).flatMap((path) =>
    [...readFileSync(path, 'utf8').matchAll(MESSAGE_KEY)].map((match) => match[1]),
  ),
);

const missing = LANGUAGES.flatMap((language) => {
  const translation = JSON.parse(readFileSync(join(TRANSLATIONS, `${language}.json`), 'utf8'));
  return [...backendKeys]
    .filter((key) => typeof textOf(translation, key) !== 'string')
    .map((key) => `${language}: ${key}`);
});

if (missing.length > 0) {
  console.error('Backend message keys without a translation:');
  missing.forEach((key) => console.error(`  ${key}`));
  process.exit(1);
}
console.log(`Message key check passed (${backendKeys.size} backend keys).`);
