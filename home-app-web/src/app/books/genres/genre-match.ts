import { GenreView } from '../data/book-models';

const IGNORED_CHARACTERS = /[\s\p{Pd}._]+/gu;
const DIACRITICS = /\p{M}+/gu;
const WORD_SEPARATORS = /[\s\p{Pd}/]+/u;
const MAX_SUGGESTIONS = 3;
const SHORTEST_INNER_MATCH = 3;

export interface Lookalike {
  readonly typed: string;
  readonly genre: string;
}

interface RankedGenre {
  readonly name: string;
  readonly books: number;
  readonly tier: number;
}

export function genreKeyOf(text: string): string {
  return text
    .normalize('NFKD')
    .replace(DIACRITICS, '')
    .replace(IGNORED_CHARACTERS, '')
    .toLowerCase()
    .replaceAll('ł', 'l');
}

export function storedGenreOf(text: string, known: readonly GenreView[]): string | undefined {
  const key = genreKeyOf(text);
  return key ? known.find((genre) => genreKeyOf(genre.name ?? '') === key)?.name : undefined;
}

export function genreSuggestions(
  fragment: string,
  known: readonly GenreView[],
  chosen: readonly string[],
): string[] {
  const typed = genreKeyOf(fragment);
  if (!typed) {
    return [];
  }
  const chosenKeys = new Set(chosen.map(genreKeyOf));
  return known
    .filter((genre) => !chosenKeys.has(genreKeyOf(genre.name ?? '')))
    .map((genre) => ranked(genre, typed))
    .filter((genre): genre is RankedGenre => genre !== null)
    .sort(byRank)
    .slice(0, MAX_SUGGESTIONS)
    .map((genre) => genre.name);
}

export function lookalikeOf(typed: string, known: readonly GenreView[]): Lookalike | undefined {
  const key = genreKeyOf(typed);
  if (!key || storedGenreOf(typed, known)) {
    return undefined;
  }
  const allowed = allowedTypos(key);
  const closest = known
    .map((genre) => ({ genre, distance: typoDistance(key, genreKeyOf(genre.name ?? '')) }))
    .filter((candidate) => candidate.distance <= allowed)
    .sort(
      (first, second) =>
        first.distance - second.distance || (second.genre.books ?? 0) - (first.genre.books ?? 0),
    )[0];
  return closest ? { typed: typed.trim(), genre: closest.genre.name ?? '' } : undefined;
}

function ranked(genre: GenreView, typed: string): RankedGenre | null {
  const name = genre.name ?? '';
  const key = genreKeyOf(name);
  const tier = tierOf(name, key, typed);
  return tier === null ? null : { name, books: genre.books ?? 0, tier };
}

function tierOf(name: string, key: string, typed: string): number | null {
  if (key.startsWith(typed)) {
    return 0;
  }
  if (name.split(WORD_SEPARATORS).some((word) => genreKeyOf(word).startsWith(typed))) {
    return 1;
  }
  if (typed.length >= SHORTEST_INNER_MATCH && key.includes(typed)) {
    return 2;
  }
  const allowed = allowedTypos(typed);
  if (allowed > 0 && typoDistance(typed, key.slice(0, typed.length)) <= allowed) {
    return 3;
  }
  return null;
}

function byRank(first: RankedGenre, second: RankedGenre): number {
  return (
    first.tier - second.tier ||
    second.books - first.books ||
    first.name.localeCompare(second.name, 'pl')
  );
}

function allowedTypos(key: string): number {
  if (key.length >= 7) {
    return 2;
  }
  return key.length >= 4 ? 1 : 0;
}

function typoDistance(first: string, second: string): number {
  const rows = first.length + 1;
  const columns = second.length + 1;
  const distances = Array.from({ length: rows }, (_, row) =>
    Array.from({ length: columns }, (_, column) => (row === 0 ? column : column === 0 ? row : 0)),
  );
  for (let row = 1; row < rows; row++) {
    for (let column = 1; column < columns; column++) {
      const cost = first[row - 1] === second[column - 1] ? 0 : 1;
      distances[row][column] = Math.min(
        distances[row - 1][column] + 1,
        distances[row][column - 1] + 1,
        distances[row - 1][column - 1] + cost,
      );
      const swapped =
        row > 1 &&
        column > 1 &&
        first[row - 1] === second[column - 2] &&
        first[row - 2] === second[column - 1];
      if (swapped) {
        distances[row][column] = Math.min(
          distances[row][column],
          distances[row - 2][column - 2] + 1,
        );
      }
    }
  }
  return distances[first.length][second.length];
}
