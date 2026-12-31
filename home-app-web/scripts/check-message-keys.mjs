import { readFileSync, readdirSync } from 'node:fs';
import { join } from 'node:path';
import { fileURLToPath } from 'node:url';

const MODULES = [
  { name: 'books', backendPrefix: 'book' },
  { name: 'finance', backendPrefix: 'finance' },
  { name: 'organizer', backendPrefix: 'organizer' },
  { name: 'sport', backendPrefix: 'sport' },
  { name: 'trips', backendPrefix: 'trips' },
].map(({ name, backendPrefix }) => ({
  name,
  backendSources: pathOf(`../../home-app-${name}/src/main/java/`),
  webSources: pathOf(`../projects/${name}/src/app/${name}/`),
  translations: pathOf(`../projects/${name}/public/i18n/`),
  backendKey: new RegExp(`"(${backendPrefix}\\.[A-Za-z.]+)"`, 'g'),
  webKey: new RegExp(`['"\`](${name}\\.[A-Za-z][A-Za-z.]*[A-Za-z])['"\`]`, 'g'),
  webPrefix: new RegExp(`['\`](${name}\\.[A-Za-z.]*[A-Za-z])\\.(?:' ?\\+|\\$\\{)`, 'g'),
}));
const TRANSLATION_FOLDERS = [
  ...MODULES.map((module) => module.translations),
  pathOf('../projects/shell/i18n/'),
];
const LANGUAGES = ['pl', 'en'];

function pathOf(address) {
  return fileURLToPath(new URL(address, import.meta.url));
}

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

function keysIn(files, pattern) {
  return new Set(
    files.flatMap((path) =>
      [...readFileSync(path, 'utf8').matchAll(pattern)].map((match) => match[1]),
    ),
  );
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

function checkModule(module) {
  const webFiles = webFilesIn(module.webSources);
  const backendKeys = keysIn(javaFilesIn(module.backendSources), module.backendKey);
  const webKeys = keysIn(webFiles, module.webKey);
  const testedPrefixes = readFileSync(
    join(module.webSources, 'shared', 'message-keys.spec.ts'),
    'utf8',
  );
  const untested = [...keysIn(webFiles, module.webPrefix)].filter(
    (prefix) => !testedPrefixes.includes(`'${prefix}':`),
  );
  if (untested.length > 0) {
    console.error(
      `Message keys built from values, missing in ${module.name} message-keys.spec.ts:`,
    );
    untested.forEach((prefix) => console.error(`  ${prefix}`));
    process.exit(1);
  }
  const missing = LANGUAGES.flatMap((language) => {
    const translation = JSON.parse(
      readFileSync(join(module.translations, `${language}.json`), 'utf8'),
    );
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
  console.log(
    `${module.name}: message key check passed (${backendKeys.size} backend and ${webKeys.size} web keys).`,
  );
}

MODULES.forEach(checkModule);
