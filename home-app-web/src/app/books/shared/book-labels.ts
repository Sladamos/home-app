import { AuthorsView, CopyStatus, DetailsView } from '../data/book-models';

export type Translate = (key: string, params?: Record<string, unknown>) => string;

export const COPY_WITH_PERSON: readonly CopyStatus[] = [
  'LENT_TO',
  'BORROWED_FROM',
  'RETURNED_TO_OWNER',
];

export function hasPerson(status: CopyStatus): boolean {
  return COPY_WITH_PERSON.includes(status);
}

const REACHABLE_COPY: Record<CopyStatus, readonly CopyStatus[]> = {
  ON_SHELF: ['ON_SHELF', 'LENT_TO'],
  LENT_TO: ['LENT_TO', 'ON_SHELF'],
  BORROWED_FROM: ['BORROWED_FROM', 'RETURNED_TO_OWNER', 'ON_SHELF'],
  RETURNED_TO_OWNER: ['RETURNED_TO_OWNER', 'BORROWED_FROM', 'ON_SHELF'],
  WISHLIST: ['WISHLIST', 'ON_SHELF', 'BORROWED_FROM'],
};

export function reachableCopy(from: CopyStatus): readonly CopyStatus[] {
  return REACHABLE_COPY[from];
}

export function seriesText(details: DetailsView | undefined, translate: Translate): string {
  return placedText(details, translate, 'books.series.volume');
}

export function seriesShortText(details: DetailsView | undefined, translate: Translate): string {
  return placedText(details, translate, 'books.series.volumeShort');
}

function placedText(
  details: DetailsView | undefined,
  translate: Translate,
  volumeKey: string,
): string {
  const series = details?.series;
  const edition = details?.edition;
  const place = series?.name
    ? translate('books.series.place.' + (series.slot ?? 'UNNUMBERED'), {
        name: series.name,
        part: series.part,
      })
    : '';
  const volume =
    edition?.volumeNumber && edition.volumeCount
      ? translate(volumeKey, { number: edition.volumeNumber, count: edition.volumeCount })
      : '';
  return [place, volume].filter((text) => text.length > 0).join(' · ');
}

export function authorNames(authors: AuthorsView | undefined): readonly string[] {
  return authors?.names ?? [];
}

export function authorsText(
  authors: AuthorsView | undefined,
  translate: (key: string) => string,
): string {
  const authorship = authors?.authorship ?? 'NAMED';
  if (authorship !== 'NAMED') {
    return translate('books.authorship.' + authorship);
  }
  return authorNames(authors).join(', ');
}

export function firstAuthorText(
  authors: AuthorsView | undefined,
  translate: (key: string) => string,
): string {
  const authorship = authors?.authorship ?? 'NAMED';
  if (authorship !== 'NAMED') {
    return translate('books.authorship.' + authorship);
  }
  return authorNames(authors)[0] ?? '';
}
