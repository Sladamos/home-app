import { execFileSync } from 'node:child_process';
import { readFileSync } from 'node:fs';

const [previousTag] = process.argv.slice(2);
const FOLDER = 'changes/phone/';
const SECTIONS = [
  { folder: `${FOLDER}books/`, title: 'Biblioteka' },
  { folder: `${FOLDER}finance/`, title: 'Finanse' },
  { folder: `${FOLDER}organizer/`, title: 'Organizer' },
  { folder: FOLDER, title: 'Telefon' },
];

function addedNoteFiles() {
  const listed = previousTag
    ? execFileSync('git', ['diff', '-M', '--name-only', '--diff-filter=A', `${previousTag}..HEAD`, '--', 'changes/'])
    : execFileSync('git', ['ls-files', '--', FOLDER]);
  return listed
    .toString()
    .split('\n')
    .map((line) => line.trim())
    .filter((line) => line.startsWith(FOLDER) && line.endsWith('.md'))
    .sort();
}

function sectionOf(file) {
  return SECTIONS.find(({ folder }) => file.slice(folder.length).indexOf('/') === -1 && file.startsWith(folder));
}

function polishNoteOf(file) {
  const line = readFileSync(file, 'utf8')
    .split(/\r?\n/)
    .map((text) => /^pl:\s*(.+)$/.exec(text.trim()))
    .find((match) => match);
  if (!line) {
    console.error(`${file} has no text for: pl`);
    process.exit(1);
  }
  return line[1].trim();
}

const files = addedNoteFiles();
const parts = SECTIONS.map(({ title }) => {
  const notes = files.filter((file) => sectionOf(file)?.title === title).map(polishNoteOf);
  return notes.length > 0 ? `### ${title}\n${notes.map((note) => `- ${note}`).join('\n')}` : '';
}).filter((part) => part !== '');
console.log(parts.length > 0 ? parts.join('\n\n') : 'Drobne poprawki.');
