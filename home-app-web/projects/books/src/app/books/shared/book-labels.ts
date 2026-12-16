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
  const edition = details?.edition;
  const volume =
    edition?.volumeNumber && edition.volumeCount
      ? translate('books.series.volume', {
          number: edition.volumeNumber,
          count: edition.volumeCount,
        })
      : '';
  return [seriesPlaceText(details, translate), volume]
    .filter((text) => text.length > 0)
    .join(' · ');
}

export function seriesPlaceText(details: DetailsView | undefined, translate: Translate): string {
  const series = details?.series;
  if (!series?.name) {
    return '';
  }
  return translate('books.series.place.' + (series.slot ?? 'UNNUMBERED'), {
    name: series.name,
    part: series.part,
  });
}

const ROMAN_NUMERALS: readonly (readonly [number, string])[] = [
  [1000, 'M'],
  [900, 'CM'],
  [500, 'D'],
  [400, 'CD'],
  [100, 'C'],
  [90, 'XC'],
  [50, 'L'],
  [40, 'XL'],
  [10, 'X'],
  [9, 'IX'],
  [5, 'V'],
  [4, 'IV'],
  [1, 'I'],
];

export function romanNumeral(value: number): string {
  let rest = value;
  let roman = '';
  for (const [amount, numeral] of ROMAN_NUMERALS) {
    while (rest >= amount) {
      roman += numeral;
      rest -= amount;
    }
  }
  return roman;
}

const DUPLICATE_NUMBER = / \(\d{1,9}\)$/;

export function titleWithVolume(
  title: string | undefined,
  volumeNumber: number | string | undefined,
): string {
  const text = title ?? '';
  const number = Number(volumeNumber);
  if (!number) {
    return text;
  }
  const copyNumber = DUPLICATE_NUMBER.exec(text);
  if (!copyNumber) {
    return `${text} ${romanNumeral(number)}`;
  }
  const base = text.slice(0, copyNumber.index);
  return `${base} ${romanNumeral(number)}${copyNumber[0]}`;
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
