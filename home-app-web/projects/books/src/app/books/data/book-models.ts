import {
  BookShelfData,
  AuthorsView,
  BookBackupChangesResponse,
  BookBackupRestoreResponse,
  ChangedBookResponse,
  RestoredBookResponse,
  ScannedBook,
  ScannerStatus,
  ScanSessionView,
  StartedScanSessionResponse,
  StartScanSessionRequest,
  NewCover,
  BookShelfPage,
  BookShelvesView,
  BookSummary,
  BookLookup,
  BookView,
  CopyView,
  DetailsView,
  DownloadBookBackupData,
  EditionProposal,
  EditionView,
  GenreView,
  IsbnCandidate,
  IsbnCandidates,
  IsbnCandidatesData,
  PatchBookRequest,
  PutBookRequest,
  ReadingView,
  SeriesPlacementView,
  SeriesStack,
  SeriesView,
  ShelfCount,
  IncompleteBook,
  ShelfEntry,
  ShelfFilterOptions,
  TrashedBook,
} from '../../api/books';

type BookBackupQuery = NonNullable<DownloadBookBackupData['query']>;

export type BookBackupFormat = NonNullable<BookBackupQuery['format']>;

export type BookPart = NonNullable<ChangedBookResponse['parts']>[number];

export type BookBackupLanguage = NonNullable<BookBackupQuery['language']>;

export type IsbnCandidatesQuery = NonNullable<IsbnCandidatesData['query']>;

export const BOOK_BACKUP_FORMATS: readonly BookBackupFormat[] = ['ZIP', 'XLSX', 'CSV'];

export type {
  AuthorsView,
  ScannedBook,
  ScannerStatus,
  ScanSessionView,
  StartedScanSessionResponse,
  StartScanSessionRequest,
  NewCover,
  BookBackupChangesResponse,
  BookBackupRestoreResponse,
  ChangedBookResponse,
  RestoredBookResponse,
  IsbnCandidate,
  IsbnCandidates,
  BookLookup,
  BookShelfPage,
  BookShelvesView,
  BookSummary,
  BookView,
  DetailsView,
  EditionProposal,
  GenreView,
  PatchBookRequest,
  PutBookRequest,
  SeriesPlacementView,
  SeriesStack,
  SeriesView,
  ShelfCount,
  IncompleteBook,
  ShelfEntry,
  ShelfFilterOptions,
  TrashedBook,
};

export type MergePatch<T> = {
  [K in keyof T]?: NonNullable<T[K]> extends unknown[]
    ? T[K] | null
    : NonNullable<T[K]> extends object
      ? MergePatch<NonNullable<T[K]>> | null
      : T[K] | null;
};

export type BookPatch = MergePatch<PatchBookRequest>;

export type CopyStatus = NonNullable<CopyView['status']>;
export type ReadingStatus = NonNullable<ReadingView['status']>;
export type BookShelf = NonNullable<ShelfCount['shelf']>;
export type Authorship = NonNullable<AuthorsView['authorship']>;
export type Binding = NonNullable<EditionView['binding']>;
export type SeriesSlot = NonNullable<SeriesPlacementView['slot']>;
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
export type ReadingShelf = NonNullable<NonNullable<BookShelfData['query']>['reading']>;
export const READING_SHELVES: readonly ReadingShelf[] = [
  'READING',
  'FINISHED',
  'NOT_READ',
  'NOT_FINISHED',
  'FAVORITE',
];
export const SERIES_SLOTS: readonly SeriesSlot[] = [
  'PART',
  'EXTRA_BEFORE_FIRST',
  'EXTRA_AFTER_PART',
  'EXTRA_AT_END',
  'UNNUMBERED',
];
export const NUMBERED_SLOTS: readonly SeriesSlot[] = ['PART', 'EXTRA_AFTER_PART'];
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

export const PALETTE_HEX = {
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
  MULTICOLOR: '#c4b5fd',
} as const;
export type PaletteColor = keyof typeof PALETTE_HEX;
export const PALETTE_COLORS = Object.keys(PALETTE_HEX) as PaletteColor[];
export const DEFAULT_COVER_COLOR = PALETTE_HEX.PURPLE;
const STARTING_PALETTE: readonly PaletteColor[] = [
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
export const STARTING_COVER_COLORS: readonly string[] = STARTING_PALETTE.map(
  (color) => PALETTE_HEX[color],
);
const LIGHT_LUMINANCE = 0.6;

export function paletteColorOf(hex: string): PaletteColor | undefined {
  return PALETTE_COLORS.find((color) => PALETTE_HEX[color] === hex.toLowerCase());
}

export function isMulticolor(hex: string): boolean {
  return hex.toLowerCase() === PALETTE_HEX.MULTICOLOR;
}

export function isLightColor(hex: string): boolean {
  const channels = [1, 3, 5].map((start) => parseInt(hex.slice(start, start + 2), 16) / 255);
  const [red, green, blue] = channels;
  return 0.2126 * red + 0.7152 * green + 0.0722 * blue > LIGHT_LUMINANCE;
}

export interface BookShelfFilters {
  readonly reading: ReadingShelf | null;
  readonly color: PaletteColor | null;
  readonly binding: Binding | null;
  readonly language: string | null;
  readonly series: string | null;
}

export const NO_SHELF_FILTERS: BookShelfFilters = {
  reading: null,
  color: null,
  binding: null,
  language: null,
  series: null,
};

export interface BookShelfQuery {
  readonly shelf: BookShelf;
  readonly search: string;
  readonly sort: BookShelfSort;
  readonly filters: BookShelfFilters;
  readonly page: number;
}

export type MissingData = NonNullable<IncompleteBook['missing']>[number];
export const MISSING_DATA: readonly MissingData[] = [
  'ISBN',
  'PUBLISHER',
  'PUBLICATION_YEAR',
  'PAGE_COUNT',
  'BINDING',
  'LANGUAGE',
  'GENRES',
  'RATING',
  'COVER',
];
