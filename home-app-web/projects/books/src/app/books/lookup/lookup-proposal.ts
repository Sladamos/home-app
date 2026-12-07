import { BINDINGS, EditionProposal, GenreView } from '../data/book-models';
import { BookDraft, CoverPhoto, splitList } from '../dialog/book-draft';
import { genreKeyOf, lookalikeOf, storedGenreOf } from '../genres/genre-match';

export type LookupField =
  | 'title'
  | 'volume'
  | 'authors'
  | 'publisher'
  | 'publicationYear'
  | 'publicationDate'
  | 'pages'
  | 'language'
  | 'binding'
  | 'series'
  | 'description';

export interface LookupRow {
  readonly field: LookupField;
  readonly current: string;
  readonly options: readonly string[];
  readonly value: string;
  readonly part: string;
  readonly chosen: boolean;
}

export interface GenreChoice {
  readonly name: string;
  readonly chosen: boolean;
}

export interface LookupChoices {
  readonly rows: readonly LookupRow[];
  readonly genres: readonly GenreChoice[];
  readonly photo: CoverPhoto | null;
}

export function lookupRowsOf(draft: BookDraft, proposal: EditionProposal): LookupRow[] {
  const rows: (LookupRow | null)[] = [
    rowOf('title', draft.title, proposal.titles ?? []),
    rowOf('volume', draft.volumeNumber, proposal.volume ? [String(proposal.volume)] : []),
    rowOf('authors', draft.authors, authorsOf(proposal)),
    rowOf('publisher', draft.publisher, proposal.publishers ?? []),
    rowOf('publicationYear', draft.publicationYear, numbersOf(proposal.publicationYears)),
    rowOf('publicationDate', draft.publicationDate, textsOf(proposal.publicationDate)),
    rowOf('pages', draft.pages, numbersOf(proposal.pageCounts)),
    rowOf('language', draft.language, textsOf(proposal.language)),
    rowOf('binding', draft.binding ?? '', textsOf(proposal.binding)),
    seriesRowOf(draft, proposal),
    rowOf('description', draft.description, textsOf(proposal.description)),
  ];
  return rows.filter((row): row is LookupRow => row !== null);
}

export function genreChoicesOf(
  draft: BookDraft,
  proposal: EditionProposal,
  known: readonly GenreView[],
): GenreChoice[] {
  const present = new Set(splitList(draft.genres).map(genreKeyOf));
  const chosen = present.size === 0;
  const choices: GenreChoice[] = [];
  for (const genre of proposal.genres ?? []) {
    const name = storedGenreOf(genre, known) ?? lookalikeOf(genre, known)?.genre ?? genre;
    const key = genreKeyOf(name);
    if (!present.has(key)) {
      present.add(key);
      choices.push({ name, chosen });
    }
  }
  return choices;
}

export function appliedLookup(
  draft: BookDraft,
  choices: LookupChoices,
  seriesIdOf: (name: string) => string,
): BookDraft {
  const chosen = choices.rows.filter((row) => row.chosen && row.value.trim());
  let applied = chosen.reduce((result, row) => withRow(result, row, seriesIdOf), draft);
  const genres = choices.genres.filter((genre) => genre.chosen).map((genre) => genre.name);
  if (genres.length) {
    applied = { ...applied, genres: [...splitList(applied.genres), ...genres].join(', ') };
  }
  return choices.photo ? { ...applied, photo: choices.photo } : applied;
}

export function chosenCount(choices: Omit<LookupChoices, 'photo'>, cover: boolean): number {
  const rows = choices.rows.filter((row) => row.chosen && row.value.trim()).length;
  const genres = choices.genres.filter((genre) => genre.chosen).length;
  return rows + genres + (cover ? 1 : 0);
}

function withRow(
  draft: BookDraft,
  row: LookupRow,
  seriesIdOf: (name: string) => string,
): BookDraft {
  const value = row.value.trim();
  switch (row.field) {
    case 'authors':
      return { ...draft, authorship: 'NAMED', authors: value };
    case 'volume':
      return { ...draft, volumeNumber: value };
    case 'publicationDate':
      return { ...draft, publicationDate: value, publicationYear: value.slice(0, 4) };
    case 'binding':
      return { ...draft, binding: BINDINGS.find((binding) => binding === value) ?? draft.binding };
    case 'series': {
      const part = row.part.trim();
      return {
        ...draft,
        series: { id: seriesIdOf(value), name: value, slot: part ? 'PART' : 'UNNUMBERED', part },
      };
    }
    default:
      return { ...draft, [row.field]: value };
  }
}

function rowOf(field: LookupField, current: string, options: readonly string[]): LookupRow | null {
  const proposed = options.filter((option) => option.trim());
  if (!proposed.length || proposed.some((option) => sameText(option, current))) {
    return null;
  }
  const empty = !current.trim();
  return { field, current, options: proposed, value: proposed[0], part: '', chosen: empty };
}

function seriesRowOf(draft: BookDraft, proposal: EditionProposal): LookupRow | null {
  const name = proposal.series?.name?.trim() ?? '';
  if (!name) {
    return null;
  }
  const part = proposal.series?.part ? String(proposal.series.part) : '';
  const current = draft.series.name;
  const samePart = !part || part === draft.series.part;
  if (sameText(name, current) && samePart) {
    return null;
  }
  const empty = !current.trim();
  return { field: 'series', current, options: [name], value: name, part, chosen: empty };
}

function authorsOf(proposal: EditionProposal): string[] {
  const authors = proposal.authors ?? [];
  return authors.length ? [authors.join(', ')] : [];
}

function numbersOf(numbers: number[] | undefined): string[] {
  return (numbers ?? []).map(String);
}

function textsOf(text: string | undefined): string[] {
  return text ? [text] : [];
}

function sameText(first: string, second: string): boolean {
  return normalized(first) === normalized(second);
}

function normalized(text: string): string {
  return text.trim().replace(/\s+/g, ' ').toLocaleLowerCase('pl');
}
