import {
  AuthorsView,
  BookShelfPage,
  BookShelvesView,
  BookSummary,
  BookView,
  CopyView,
  DetailsView,
  EditionView,
  PatchBookRequest,
  PutBookRequest,
  ReadingView,
  ShelfCount,
  TrashedBook,
} from '../../api/books';

export type {
  AuthorsView,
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
export type Authorship = NonNullable<AuthorsView['authorship']>;
export type CoverColor = NonNullable<DetailsView['coverColors']>[number];
export type Binding = NonNullable<EditionView['binding']>;
export type BookShelfSort = 'TITLE' | 'AUTHOR' | 'RATING' | 'RECENTLY_ADDED' | 'COLORS';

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
  'COLORS',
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
export const AUTHORSHIPS: readonly Authorship[] = ['NAMED', 'UNKNOWN', 'COLLECTIVE'];
export const BINDINGS: readonly Binding[] = ['PAPERBACK', 'HARDCOVER'];
export const LANGUAGES: readonly string[] = [
  'pl',
  'en',
  'de',
  'fr',
  'es',
  'it',
  'ru',
  'uk',
  'cs',
  'sk',
  'ja',
  'la',
];

export const COVER_COLOR_HEX: Readonly<Record<CoverColor, string>> = {
  BLACK: '#1f1f23',
  GRAY: '#6b6b74',
  SILVER: '#aeb6c1',
  WHITE: '#efece4',
  BEIGE: '#d6c29c',
  BROWN: '#7a5134',
  GOLD: '#b8891a',
  YELLOW: '#e8b923',
  ORANGE: '#dd6f1f',
  RED: '#b3262d',
  PINK: '#e27aa1',
  FUCHSIA: '#b51f72',
  PURPLE: '#6d28d9',
  DARK_BLUE: '#1d2f6b',
  BLUE: '#2f73c9',
  TURQUOISE: '#1f9894',
  DARK_GREEN: '#1c4d2e',
  GREEN: '#2f8a3e',
  LIGHT_GREEN: '#86bd45',
  MULTICOLOR: '#cbbdf3',
};
export const COVER_COLORS = Object.keys(COVER_COLOR_HEX) as CoverColor[];
export const LIGHT_COVER_COLORS: readonly CoverColor[] = [
  'SILVER',
  'WHITE',
  'BEIGE',
  'YELLOW',
  'LIGHT_GREEN',
  'MULTICOLOR',
];
export const DEFAULT_COVER_COLORS: readonly CoverColor[] = ['PURPLE'];
export const STARTING_COVER_COLORS: readonly CoverColor[] = [
  'PURPLE',
  'FUCHSIA',
  'RED',
  'ORANGE',
  'GOLD',
  'DARK_GREEN',
  'TURQUOISE',
  'DARK_BLUE',
  'BLACK',
  'BROWN',
];
export const MAX_COVER_COLORS = 5;

export interface BookShelfFilters {
  readonly color: CoverColor | null;
  readonly binding: Binding | null;
  readonly language: string | null;
}

export const NO_SHELF_FILTERS: BookShelfFilters = { color: null, binding: null, language: null };

export interface BookShelfQuery {
  readonly shelf: BookShelf;
  readonly search: string;
  readonly sort: BookShelfSort;
  readonly filters: BookShelfFilters;
  readonly page: number;
}
