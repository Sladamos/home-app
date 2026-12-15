import { BookSummary, SeriesSlot } from '../data/book-models';

export interface SeriesPart {
  readonly part: number;
  readonly books: readonly BookSummary[];
}

const LAST_KEY = Number.MAX_SAFE_INTEGER;
const MAX_ORDER = 9999;
const UNNUMBERED_START = LAST_KEY - MAX_ORDER - 1;

export function partsOf(books: readonly BookSummary[]): SeriesPart[] {
  const byPart = new Map<number, BookSummary[]>();
  for (const book of books) {
    const series = book.details?.series;
    if (series?.slot === 'PART' && series.part) {
      byPart.set(series.part, [...(byPart.get(series.part) ?? []), book]);
    }
  }
  return [...byPart.entries()]
    .sort(([first], [second]) => first - second)
    .map(([part, partBooks]) => ({ part, books: partBooks }));
}

export function movedPart(parts: readonly SeriesPart[], from: number, to: number): SeriesPart[] {
  const moved = [...parts];
  const [part] = moved.splice(from, 1);
  moved.splice(to, 0, part);
  return moved;
}

export function partIndexOf(parts: readonly SeriesPart[], book: BookSummary): number {
  return parts.findIndex((part) => part.books.some((partBook) => partBook.id === book.id));
}

export function unnumberedOf(books: readonly BookSummary[]): BookSummary[] {
  return books.filter((book) => book.details?.series?.slot === 'UNNUMBERED');
}

export function placeOf(
  parts: readonly SeriesPart[],
  unnumbered: readonly BookSummary[],
  book: BookSummary,
): number {
  const part = partIndexOf(parts, book);
  if (part >= 0) {
    return part;
  }
  const unnumberedIndex = unnumbered.findIndex((found) => found.id === book.id);
  return unnumberedIndex >= 0 ? parts.length + unnumberedIndex : -1;
}

export function samePlaceGroup(partCount: number, first: number, second: number): boolean {
  return first >= 0 && second >= 0 && first < partCount === second < partCount;
}

export function movedBook(
  unnumbered: readonly BookSummary[],
  from: number,
  to: number,
): BookSummary[] {
  const moved = [...unnumbered];
  const [book] = moved.splice(from, 1);
  moved.splice(to, 0, book);
  return moved;
}

export function reorderedUnnumbered(
  books: readonly BookSummary[],
  newOrder: readonly BookSummary[],
): BookSummary[] {
  const newPlaces = new Map(newOrder.map((book, index) => [book.id, index + 1]));
  return books
    .map((book) => placedInOrder(book, newPlaces.get(book.id)))
    .sort((first, second) => readingKeyOf(first) - readingKeyOf(second) || byVolume(first, second));
}

function placedInOrder(book: BookSummary, order: number | undefined): BookSummary {
  const series = book.details?.series;
  if (!series || order === undefined) {
    return book;
  }
  return { ...book, details: { ...book.details, series: { ...series, order } } };
}

export function reorderedBooks(
  books: readonly BookSummary[],
  newOrder: readonly SeriesPart[],
): BookSummary[] {
  const newNumbers = new Map(newOrder.map((part, index) => [part.part, index + 1]));
  return books
    .map((book) => renumbered(book, newNumbers))
    .sort((first, second) => readingKeyOf(first) - readingKeyOf(second) || byVolume(first, second));
}

function renumbered(book: BookSummary, newNumbers: Map<number, number>): BookSummary {
  const series = book.details?.series;
  const numbered = series?.slot === 'PART' || series?.slot === 'EXTRA_AFTER_PART';
  const newPart = series?.part ? newNumbers.get(series.part) : undefined;
  if (!series || !numbered || newPart === undefined) {
    return book;
  }
  return { ...book, details: { ...book.details, series: { ...series, part: newPart } } };
}

function readingKeyOf(book: BookSummary): number {
  const series = book.details?.series;
  const part = series?.part ?? 0;
  const keys: Record<SeriesSlot, number> = {
    EXTRA_BEFORE_FIRST: 0,
    PART: 2 * part,
    EXTRA_AFTER_PART: 2 * part + 1,
    EXTRA_AT_END: UNNUMBERED_START - 1,
    UNNUMBERED: series?.order ? UNNUMBERED_START + series.order : LAST_KEY,
  };
  return keys[series?.slot ?? 'UNNUMBERED'];
}

function byVolume(first: BookSummary, second: BookSummary): number {
  return (first.details?.edition?.volumeNumber ?? 0) - (second.details?.edition?.volumeNumber ?? 0);
}
