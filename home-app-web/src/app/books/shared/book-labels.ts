import { AuthorsView, CopyStatus } from '../data/book-models';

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
