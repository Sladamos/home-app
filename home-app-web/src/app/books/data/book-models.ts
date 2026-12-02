import {
  BookShelfPage,
  BookShelvesView,
  BookSummary,
  BookView,
  CopyView,
  PatchBookRequest,
  PutBookRequest,
  ReadingView,
  ShelfCount,
  TrashedBook,
} from '../../api/books';

export type {
  BookShelfPage,
  BookShelvesView,
  BookSummary,
  BookView,
  PatchBookRequest,
  PutBookRequest,
  ShelfCount,
  TrashedBook,
};

export type CopyStatus = NonNullable<CopyView['status']>;
export type ReadingStatus = NonNullable<ReadingView['status']>;
export type BookShelf = NonNullable<ShelfCount['shelf']>;
export type BookShelfSort = 'TITLE' | 'AUTHOR' | 'RATING' | 'RECENTLY_ADDED';

export const COPY_STATUSES: readonly CopyStatus[] = [
  'ON_SHELF',
  'LENT_TO',
  'BORROWED_FROM',
  'RETURNED_TO_OWNER',
  'WISHLIST',
];
export const READING_STATUSES: readonly ReadingStatus[] = ['NOT_READ', 'READING', 'FINISHED'];
export const SHELF_SORTS: readonly BookShelfSort[] = [
  'TITLE',
  'AUTHOR',
  'RATING',
  'RECENTLY_ADDED',
];
export const COPY_SHELVES: readonly BookShelf[] = [
  'ALL',
  'ON_SHELF',
  'LENT_TO',
  'BORROWED_FROM',
  'RETURNED_TO_OWNER',
  'WISHLIST',
];
export const READING_SHELVES: readonly BookShelf[] = ['READING', 'FINISHED', 'FAVORITE'];
export const DEFAULT_COVER_COLOR = '#6d28d9';

export interface BookShelfQuery {
  readonly shelf: BookShelf;
  readonly search: string;
  readonly sort: BookShelfSort;
  readonly page: number;
}
