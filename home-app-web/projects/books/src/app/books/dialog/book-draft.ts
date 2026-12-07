import {
  Authorship,
  Binding,
  BookView,
  CopyStatus,
  DEFAULT_COVER_COLOR,
  NUMBERED_SLOTS,
  BookPatch,
  MergePatch,
  PatchBookRequest,
  PutBookRequest,
  ReadingStatus,
  SeriesPlacementView,
  SeriesSlot,
} from '../data/book-models';
import { hasPerson } from '../shared/book-labels';

export type CoverPhoto =
  | { readonly kind: 'none' }
  | { readonly kind: 'saved'; readonly coverId: string; readonly url: string }
  | { readonly kind: 'chosen'; readonly file: Blob; readonly url: string };

export interface CopyDraft {
  readonly status: CopyStatus;
  readonly person: string;
  readonly since: string;
}

export interface ReadingDraft {
  readonly status: ReadingStatus;
  readonly finishedOn: string;
}

export interface SeriesDraft {
  readonly id: string;
  readonly name: string;
  readonly slot: SeriesSlot;
  readonly part: string;
}

export const NO_SERIES: SeriesDraft = {
  id: '',
  name: '',
  slot: 'PART',
  part: '',
};

export interface BookDraft {
  readonly copy: CopyDraft;
  readonly reading: ReadingDraft;
  readonly rating: number | null;
  readonly favorite: boolean;
  readonly title: string;
  readonly authorship: Authorship;
  readonly authors: string;
  readonly genres: string;
  readonly series: SeriesDraft;
  readonly publisher: string;
  readonly isbn: string;
  readonly pages: string;
  readonly publicationYear: string;
  readonly publicationDate: string;
  readonly binding: Binding | null;
  readonly language: string;
  readonly filmCover: boolean;
  readonly volumeNumber: string;
  readonly volumeCount: string;
  readonly description: string;
  readonly color: string;
  readonly photo: CoverPhoto;
}

export type DraftPart = keyof BookDraft;
export type DraftField =
  | 'title'
  | 'authors'
  | 'isbn'
  | 'pages'
  | 'publicationYear'
  | 'description'
  | 'seriesPart'
  | 'volume'
  | 'copyPerson'
  | 'copySince';
export type DraftErrors = Partial<Record<DraftField, string>>;

export const DRAFT_PARTS: readonly DraftPart[] = [
  'copy',
  'reading',
  'rating',
  'favorite',
  'title',
  'authorship',
  'authors',
  'genres',
  'series',
  'publisher',
  'isbn',
  'pages',
  'publicationYear',
  'publicationDate',
  'binding',
  'language',
  'filmCover',
  'volumeNumber',
  'volumeCount',
  'description',
  'color',
  'photo',
];

const DETAIL_PARTS: readonly DraftPart[] = [
  'rating',
  'favorite',
  'genres',
  'series',
  'publisher',
  'isbn',
  'pages',
  'publicationYear',
  'publicationDate',
  'binding',
  'language',
  'filmCover',
  'volumeNumber',
  'volumeCount',
  'description',
  'color',
];

const POSITIVE_NUMBER = /^\d+$/;
const MAX_DESCRIPTION = 300;
const LAST_YEAR = 9999;
const MAX_PART = 999;
const MAX_VOLUMES = 99;

export function emptyDraft(color: string): BookDraft {
  return {
    copy: { status: 'ON_SHELF', person: '', since: '' },
    reading: { status: 'NOT_READ', finishedOn: '' },
    rating: null,
    favorite: false,
    title: '',
    authorship: 'NAMED',
    authors: '',
    genres: '',
    series: NO_SERIES,
    publisher: '',
    isbn: '',
    pages: '',
    publicationYear: '',
    publicationDate: '',
    binding: null,
    language: '',
    filmCover: false,
    volumeNumber: '',
    volumeCount: '',
    description: '',
    color,
    photo: { kind: 'none' },
  };
}

export function draftOf(book: BookView, coverUrl: (coverId: string) => string): BookDraft {
  const details = book.details ?? {};
  const edition = details.edition ?? {};
  return {
    copy: {
      status: book.copy?.status ?? 'ON_SHELF',
      person: book.copy?.person ?? '',
      since: book.copy?.since ?? '',
    },
    reading: {
      status: book.reading?.status ?? 'NOT_READ',
      finishedOn: book.reading?.finishedOn ?? '',
    },
    rating: details.rating ?? null,
    favorite: details.favorite ?? false,
    title: book.title ?? '',
    authorship: book.authors?.authorship ?? 'NAMED',
    authors: (book.authors?.names ?? []).join(', '),
    genres: (details.genres ?? []).join(', '),
    series: seriesDraftOf(details.series),
    publisher: edition.publisher ?? '',
    isbn: edition.isbn ?? '',
    pages: edition.pageCount ? String(edition.pageCount) : '',
    publicationYear: edition.publicationYear ? String(edition.publicationYear) : '',
    publicationDate: edition.publicationDate ?? '',
    binding: edition.binding ?? null,
    language: edition.language ?? '',
    filmCover: edition.filmCover ?? false,
    volumeNumber: edition.volumeNumber ? String(edition.volumeNumber) : '',
    volumeCount: edition.volumeCount ? String(edition.volumeCount) : '',
    description: details.description ?? '',
    color: details.coverColor ?? DEFAULT_COVER_COLOR,
    photo: book.coverId
      ? { kind: 'saved', coverId: book.coverId, url: coverUrl(book.coverId) }
      : { kind: 'none' },
  };
}

function seriesDraftOf(series: SeriesPlacementView | undefined): SeriesDraft {
  if (!series?.id) {
    return NO_SERIES;
  }
  return {
    id: series.id,
    name: series.name ?? '',
    slot: series.slot ?? 'UNNUMBERED',
    part: series.part ? String(series.part) : '',
  };
}

export function inSeries(draft: BookDraft): boolean {
  return draft.series.name.trim().length > 0;
}

export function numberedSlot(slot: SeriesSlot): boolean {
  return NUMBERED_SLOTS.includes(slot);
}

export function canAddNextVolume(draft: BookDraft): boolean {
  const { volumeNumber, volumeCount } = draft;
  return !!volumeNumber && Number(volumeNumber) < Number(volumeCount);
}

function nextInSeries(saved: BookDraft, color: string, series: SeriesDraft): BookDraft {
  return { ...nextOf(saved, color), series };
}

function nextOf(saved: BookDraft, color: string): BookDraft {
  return {
    ...emptyDraft(color),
    authorship: saved.authorship,
    authors: saved.authors,
    genres: saved.genres,
    publisher: saved.publisher,
    binding: saved.binding,
    language: saved.language,
  };
}

export function nextPartDraft(saved: BookDraft, color: string): BookDraft {
  const { part, slot } = saved.series;
  const nextPart = numberedSlot(slot) && part ? String(Number(part) + 1) : '';
  return nextInSeries(saved, color, {
    ...NO_SERIES,
    id: saved.series.id,
    name: saved.series.name,
    part: nextPart,
  });
}

export function nextVolumeDraft(saved: BookDraft, color: string): BookDraft {
  return {
    ...nextOf(saved, color),
    title: saved.title,
    series: saved.series,
    isbn: '',
    volumeNumber: String(Number(saved.volumeNumber) + 1),
    volumeCount: saved.volumeCount,
  };
}

export function splitList(text: string): string[] {
  return text
    .split(',')
    .map((item) => item.trim())
    .filter((item) => item.length > 0);
}

export function changedParts(draft: BookDraft, saved: BookDraft): DraftPart[] {
  return DRAFT_PARTS.filter((part) => !samePart(part, draft, saved));
}

export function draftErrors(draft: BookDraft): DraftErrors {
  const errors: DraftErrors = {};
  if (!draft.title.trim()) {
    errors.title = 'book.validation.title';
  }
  if (draft.authorship === 'NAMED' && splitList(draft.authors).length === 0) {
    errors.authors = 'book.authors.required';
  }
  if (draft.isbn.trim() && !isbnValid(draft.isbn)) {
    errors.isbn = 'book.validation.isbn';
  }
  const pages = draft.pages.trim();
  if (pages && !(POSITIVE_NUMBER.test(pages) && Number(pages) > 0)) {
    errors.pages = 'book.validation.pages';
  }
  const yearProblem = publicationYearProblem(draft);
  if (yearProblem) {
    errors.publicationYear = yearProblem;
  }
  if (draft.description.trim().length > MAX_DESCRIPTION) {
    errors.description = 'book.validation.description';
  }
  if (inSeries(draft) && numberedSlot(draft.series.slot)) {
    addSeriesPartError(draft.series, errors);
  }
  addVolumeError(draft, errors);
  return errors;
}

function addSeriesPartError(series: SeriesDraft, errors: DraftErrors): void {
  if (!wholeNumberUpTo(series.part, MAX_PART)) {
    errors.seriesPart = 'book.validation.seriesPosition';
  }
}

function addVolumeError(draft: BookDraft, errors: DraftErrors): void {
  const number = draft.volumeNumber.trim();
  const count = draft.volumeCount.trim();
  if (!number && !count) {
    return;
  }
  const volumesValid =
    wholeNumberUpTo(number, MAX_VOLUMES) &&
    wholeNumberUpTo(count, MAX_VOLUMES) &&
    Number(number) <= Number(count);
  if (!volumesValid) {
    errors.volume = 'book.validation.volume';
  }
}

function wholeNumberUpTo(text: string, max: number): boolean {
  const trimmed = text.trim();
  return POSITIVE_NUMBER.test(trimmed) && Number(trimmed) >= 1 && Number(trimmed) <= max;
}

function publicationYearProblem(draft: BookDraft): string | null {
  const year = draft.publicationYear.trim();
  if (!year) {
    return null;
  }
  if (!POSITIVE_NUMBER.test(year) || Number(year) < 1 || Number(year) > LAST_YEAR) {
    return 'book.validation.publicationYear';
  }
  const yearPrefix = `${year.padStart(4, '0')}-`;
  if (draft.publicationDate && !draft.publicationDate.startsWith(yearPrefix)) {
    return 'book.validation.publicationDate';
  }
  return null;
}

export function newBookErrors(draft: BookDraft): DraftErrors {
  const errors = draftErrors(draft);
  const problem = copyProblem(draft.copy);
  if (problem === 'books.copy.problem.date') {
    errors.copySince = problem;
  } else if (problem) {
    errors.copyPerson = problem;
  }
  return errors;
}

export function copyProblem(copy: CopyDraft): string | null {
  if (!hasPerson(copy.status)) {
    return null;
  }
  if (!copy.person.trim()) {
    return copy.status === 'BORROWED_FROM'
      ? 'books.copy.problem.owner'
      : 'books.copy.problem.person';
  }
  return copy.since ? null : 'books.copy.problem.date';
}

export function isbnValid(raw: string): boolean {
  const digits = raw.replace(/[\s-]/g, '').toUpperCase();
  if (/^\d{13}$/.test(digits)) {
    const sum = [...digits].reduce(
      (total, digit, index) => total + Number(digit) * (index % 2 ? 3 : 1),
      0,
    );
    return sum % 10 === 0;
  }
  if (/^\d{9}[\dX]$/.test(digits)) {
    const sum = [...digits].reduce(
      (total, digit, index) => total + (digit === 'X' ? 10 : Number(digit)) * (10 - index),
      0,
    );
    return sum % 11 === 0;
  }
  return false;
}

export function patchRequestOf(draft: BookDraft, saved: BookDraft): BookPatch {
  const changed = changedParts(draft, saved);
  const request: BookPatch = {};
  if (changed.includes('title')) {
    request.title = draft.title.trim();
  }
  if (changed.includes('authors') || changed.includes('authorship')) {
    request.authorship = draft.authorship;
    request.authors = authorsOf(draft);
  }
  if (changed.some((part) => DETAIL_PARTS.includes(part))) {
    request.details = mergePatchOf(detailsRequestOf(draft));
  }
  if (changed.includes('copy')) {
    request.copy = copyRequestOf(draft.copy);
  }
  if (changed.includes('reading')) {
    request.reading = readingRequestOf(draft.reading);
  }
  return request;
}

export function putRequestOf(draft: BookDraft): PutBookRequest {
  return {
    title: draft.title.trim(),
    authorship: draft.authorship,
    authors: authorsOf(draft),
    details: detailsRequestOf(draft),
    copy: copyRequestOf(draft.copy),
    reading: readingRequestOf(draft.reading),
  };
}

function authorsOf(draft: BookDraft): string[] {
  return draft.authorship === 'NAMED' ? splitList(draft.authors) : [];
}

function detailsRequestOf(draft: BookDraft): NonNullable<PatchBookRequest['details']> {
  return {
    genres: splitList(draft.genres),
    description: textOrUndefined(draft.description),
    rating: draft.rating ?? undefined,
    favorite: draft.favorite,
    coverColor: draft.color,
    series: seriesRequestOf(draft),
    edition: {
      isbn: textOrUndefined(draft.isbn),
      publisher: textOrUndefined(draft.publisher),
      publicationYear: numberOrUndefined(draft.publicationYear),
      publicationDate: draft.publicationDate || undefined,
      binding: draft.binding ?? undefined,
      language: draft.language || undefined,
      pageCount: numberOrUndefined(draft.pages),
      filmCover: draft.filmCover,
      volumeNumber: numberOrUndefined(draft.volumeNumber),
      volumeCount: numberOrUndefined(draft.volumeCount),
    },
  };
}

function seriesRequestOf(draft: BookDraft): NonNullable<PatchBookRequest['details']>['series'] {
  const series = draft.series;
  if (!inSeries(draft)) {
    return undefined;
  }
  return {
    id: series.id,
    slot: series.slot,
    part: numberedSlot(series.slot) ? numberOrUndefined(series.part) : undefined,
  };
}

function copyRequestOf(copy: CopyDraft): NonNullable<PatchBookRequest['copy']> {
  return hasPerson(copy.status)
    ? { status: copy.status, person: copy.person.trim(), since: copy.since }
    : { status: copy.status };
}

function readingRequestOf(reading: ReadingDraft): NonNullable<PatchBookRequest['reading']> {
  return reading.status === 'FINISHED' && reading.finishedOn
    ? { status: reading.status, finishedOn: reading.finishedOn }
    : { status: reading.status };
}

function mergePatchOf<T extends object>(request: T): MergePatch<T> {
  const entries = Object.entries(request).map(([key, value]) => [key, mergeValueOf(value)]);
  return Object.fromEntries(entries) as MergePatch<T>;
}

function mergeValueOf(value: unknown): unknown {
  if (value === undefined) {
    return null;
  }
  if (value !== null && typeof value === 'object' && !Array.isArray(value)) {
    return mergePatchOf(value);
  }
  return value;
}

function textOrUndefined(text: string): string | undefined {
  const trimmed = text.trim();
  return trimmed ? trimmed : undefined;
}

function numberOrUndefined(text: string): number | undefined {
  const trimmed = text.trim();
  return trimmed ? Number(trimmed) : undefined;
}

function samePart(part: DraftPart, draft: BookDraft, saved: BookDraft): boolean {
  if (part === 'photo') {
    return samePhoto(draft.photo, saved.photo);
  }
  return JSON.stringify(draft[part]) === JSON.stringify(saved[part]);
}

function samePhoto(draft: CoverPhoto, saved: CoverPhoto): boolean {
  return draft.kind === saved.kind && photoUrlOf(draft) === photoUrlOf(saved);
}

function photoUrlOf(photo: CoverPhoto): string | undefined {
  return photo.kind === 'none' ? undefined : photo.url;
}
