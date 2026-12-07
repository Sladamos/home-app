import { execFileSync } from 'node:child_process';
import { readFileSync, writeFileSync } from 'node:fs';

const [module, version, previousTag, output] = process.argv.slice(2);
const LANGUAGES = ['pl', 'en'];

function addedNoteFiles() {
  const folder = `changes/${module}/`;
  const range = previousTag ? [`${previousTag}..HEAD`] : [];
  const listed = previousTag
    ? execFileSync('git', ['diff', '--name-only', '--diff-filter=A', ...range, '--', folder])
    : execFileSync('git', ['ls-files', '--', folder]);
  return listed
    .toString()
    .split('\n')
    .map((line) => line.trim())
    .filter((line) => line.endsWith('.md'))
    .sort();
}

function noteOf(file) {
  const note = {};
  for (const line of readFileSync(file, 'utf8').split(/\r?\n/)) {
    const match = /^(pl|en):\s*(.+)$/.exec(line.trim());
    if (match) {
      note[match[1]] = match[2].trim();
    }
  }
  const missing = LANGUAGES.filter((language) => !note[language]);
  if (missing.length > 0) {
    console.error(`${file} has no text for: ${missing.join(', ')}`);
    process.exit(1);
  }
  return note;
}

const changes = addedNoteFiles().map(noteOf);
writeFileSync(output, `${JSON.stringify({ module, version, changes }, null, 2)}\n`);
console.log(`${changes.length} notes for ${module} ${version} written to ${output}`);
