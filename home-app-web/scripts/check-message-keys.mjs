import { readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

const BACKEND_SOURCES = fileURLToPath(
  new URL('../../home-app-books/src/main/java/', import.meta.url),
);
const TRANSLATIONS = fileURLToPath(new URL('../projects/books/public/i18n/', import.meta.url));
const MESSAGE_KEY = /"(book\.[A-Za-z.]+)"/g;
const WEB_SOURCES = fileURLToPath(new URL('../projects/books/src/app/books/', import.meta.url));
const WEB_KEY = /['"`](books\.[A-Za-z][A-Za-z.]*[A-Za-z])['"`]/g;
const WEB_PREFIX = /['`](books\.[A-Za-z.]*[A-Za-z])\.(?:' ?\+|\$\{)/g;
const VALUES_TEST = join(WEB_SOURCES, 'shared', 'message-keys.spec.ts');
const TRANSLATION_FOLDERS = [
  TRANSLATIONS,
  fileURLToPath(new URL('../projects/finance/public/i18n/', import.meta.url)),
  fileURLToPath(new URL('../projects/shell/i18n/', import.meta.url)),
];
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

function webFilesIn(folder) {
  return readdirSync(folder, { withFileTypes: true }).flatMap((entry) => {
    const path = join(folder, entry.name);
    if (entry.isDirectory()) {
      return webFilesIn(path);
    }
    return /(?<!\.spec)\.(ts|html)$/.test(path) ? [path] : [];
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

const webKeys = new Set(
  webFilesIn(WEB_SOURCES).flatMap((path) =>
    [...readFileSync(path, 'utf8').matchAll(WEB_KEY)].map((match) => match[1]),
  ),
);

const testedPrefixes = readFileSync(VALUES_TEST, 'utf8');
const untested = [
  ...new Set(
    webFilesIn(WEB_SOURCES).flatMap((path) =>
      [...readFileSync(path, 'utf8').matchAll(WEB_PREFIX)].map((match) => match[1]),
    ),
  ),
].filter((prefix) => !testedPrefixes.includes(`'${prefix}':`));
if (untested.length > 0) {
  console.error('Message keys built from values, missing in message-keys.spec.ts:');
  untested.forEach((prefix) => console.error(`  ${prefix}`));
  process.exit(1);
}

function keysOf(node, prefix = '') {
  return typeof node === 'object'
    ? Object.entries(node).flatMap(([name, child]) => keysOf(child, `${prefix}.${name}`))
    : [prefix.slice(1)];
}

const onlyInOne = TRANSLATION_FOLDERS.flatMap((folder) => {
  const [polish, english] = LANGUAGES.map(
    (language) =>
      new Set(keysOf(JSON.parse(readFileSync(join(folder, `${language}.json`), 'utf8')))),
  );
  return [...polish.symmetricDifference(english)];
});
if (onlyInOne.length > 0) {
  console.error('Message keys translated into one language only:');
  onlyInOne.forEach((key) => console.error(`  ${key}`));
  process.exit(1);
}

const missing = LANGUAGES.flatMap((language) => {
  const translation = JSON.parse(readFileSync(join(TRANSLATIONS, `${language}.json`), 'utf8'));
  const withoutText = [...backendKeys].filter(
    (key) => typeof textOf(translation, key) !== 'string',
  );
  const unknown = [...webKeys].filter((key) => textOf(translation, key) === undefined);
  return [...withoutText, ...unknown].map((key) => `${language}: ${key}`);
});

if (missing.length > 0) {
  console.error('Message keys without a translation:');
  missing.forEach((key) => console.error(`  ${key}`));
  process.exit(1);
}
console.log(`Message key check passed (${backendKeys.size} backend and ${webKeys.size} web keys).`);
