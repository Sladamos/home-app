import { readFileSync, readdirSync } from 'node:fs';
import { join, relative } from 'node:path';
import { fileURLToPath } from 'node:url';

const SOURCE_ROOT = fileURLToPath(new URL('../src/app/', import.meta.url));
const TRANSLATED_ATTRIBUTES = ['aria-label', 'title', 'placeholder', 'alt'];
const LETTER = /\p{L}/u;

function filesIn(folder) {
  return readdirSync(folder, { withFileTypes: true }).flatMap((entry) => {
    const path = join(folder, entry.name);
    return entry.isDirectory() ? filesIn(path) : [path];
  });
}

function templatesOf(path) {
  const source = readFileSync(path, 'utf8');
  if (path.endsWith('.html')) {
    return [source];
  }
  const inline = [...source.matchAll(/template:\s*`([\s\S]*?)`/g)];
  return inline.map((match) => match[1]);
}

function problemsIn(template) {
  const withoutComments = template.replace(/<!--[\s\S]*?-->/g, '');
  const problems = [];
  for (const attribute of TRANSLATED_ATTRIBUTES) {
    const literal = new RegExp(`(?<![\\w\\[.-])${attribute}="([^"]*)"`, 'g');
    for (const match of withoutComments.matchAll(literal)) {
      if (LETTER.test(match[1])) {
        problems.push(`${attribute}="${match[1]}"`);
      }
    }
  }
  const text = withoutComments
    .replace(/<svg[\s\S]*?<\/svg>/g, '')
    .replace(/\{\{[\s\S]*?\}\}/g, '')
    .replace(/<(?:[^>"']|"[^"]*"|'[^']*')*>/g, '\n')
    .replace(/@(if|else|for|switch|case|default|empty|defer)\b[^{]*\{/g, '')
    .replace(/[{}]/g, '');
  for (const line of text.split('\n')) {
    const trimmed = line.trim();
    if (trimmed && LETTER.test(trimmed)) {
      problems.push(trimmed);
    }
  }
  return problems;
}

const files = filesIn(SOURCE_ROOT).filter(
  (path) => (path.endsWith('.html') || path.endsWith('.ts')) && !path.endsWith('.spec.ts'),
);
const failures = files.flatMap((path) =>
  templatesOf(path)
    .flatMap(problemsIn)
    .map((problem) => `${relative(SOURCE_ROOT, path)}: ${problem}`),
);

if (failures.length > 0) {
  console.error('Text must come from translations (public/i18n/*.json):');
  failures.forEach((failure) => console.error(`  ${failure}`));
  process.exit(1);
}
console.log(`Template text check passed (${files.length} files).`);
