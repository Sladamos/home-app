import {
  BookView,
  CopyStatus,
  DEFAULT_COVER_COLOR,
  PatchBookRequest,
  PutBookRequest,
  ReadingStatus,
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

export interface BookDraft {
  readonly copy: CopyDraft;
  readonly reading: ReadingDraft;
  readonly rating: number | null;
  readonly favorite: boolean;
  readonly title: string;
  readonly authors: string;
  readonly genres: string;
  readonly publisher: string;
  readonly isbn: string;
  readonly pages: string;
  readonly description: string;
  readonly color: string;
  readonly photo: CoverPhoto;
}

export type DraftPart = keyof BookDraft;
export type DraftField =
  'title' | 'authors' | 'isbn' | 'pages' | 'description' | 'copyPerson' | 'copySince';
export type DraftErrors = Partial<Record<DraftField, string>>;

export const DRAFT_PARTS: readonly DraftPart[] = [
  'copy',
  'reading',
  'rating',
  'favorite',
  'title',
  'authors',
  'genres',
  'publisher',
  'isbn',
  'pages',
  'description',
  'color',
  'photo',
];

const DETAIL_PARTS: readonly DraftPart[] = [
  'rating',
  'favorite',
  'genres',
  'publisher',
  'isbn',
  'pages',
  'description',
  'color',
];

const POSITIVE_NUMBER = /^\d+$/;
const MAX_DESCRIPTION = 300;

export function emptyDraft(color: string): BookDraft {
  return {
    copy: { status: 'ON_SHELF', person: '', since: '' },
    reading: { status: 'NOT_READ', finishedOn: '' },
    rating: null,
    favorite: false,
    title: '',
    authors: '',
    genres: '',
    publisher: '',
    isbn: '',
    pages: '',
    description: '',
    color,
    photo: { kind: 'none' },
  };
}

export function draftOf(book: BookView, coverUrl: (coverId: string) => string): BookDraft {
  const details = book.details ?? {};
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
    authors: (book.authors ?? []).join(', '),
    genres: (details.genres ?? []).join(', '),
    publisher: details.publisher ?? '',
    isbn: details.isbn ?? '',
    pages: details.pageCount ? String(details.pageCount) : '',
    description: details.description ?? '',
    color: details.coverColor ?? DEFAULT_COVER_COLOR,
    photo: book.coverId
      ? { kind: 'saved', coverId: book.coverId, url: coverUrl(book.coverId) }
      : { kind: 'none' },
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
  if (splitList(draft.authors).length === 0) {
    errors.authors = 'book.authors.required';
  }
  if (draft.isbn.trim() && !isbnValid(draft.isbn)) {
    errors.isbn = 'book.validation.isbn';
  }
  const pages = draft.pages.trim();
  if (pages && !(POSITIVE_NUMBER.test(pages) && Number(pages) > 0)) {
    errors.pages = 'book.validation.pages';
  }
  if (draft.description.trim().length > MAX_DESCRIPTION) {
    errors.description = 'book.validation.description';
  }
  return errors;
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

export function patchRequestOf(draft: BookDraft, saved: BookDraft): PatchBookRequest {
  const changed = changedParts(draft, saved);
  const request: PatchBookRequest = {};
  if (changed.includes('title')) {
    request.title = draft.title.trim();
  }
  if (changed.includes('authors')) {
    request.authors = splitList(draft.authors);
  }
  if (changed.some((part) => DETAIL_PARTS.includes(part))) {
    request.details = detailsRequestOf(draft);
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
    authors: splitList(draft.authors),
    details: detailsRequestOf(draft),
    copy: copyRequestOf(draft.copy),
    reading: { status: 'NOT_READ' },
  };
}

function detailsRequestOf(draft: BookDraft): NonNullable<PatchBookRequest['details']> {
  return {
    genres: splitList(draft.genres),
    isbn: textOrUndefined(draft.isbn),
    description: textOrUndefined(draft.description),
    publisher: textOrUndefined(draft.publisher),
    pageCount: draft.pages.trim() ? Number(draft.pages.trim()) : undefined,
    rating: draft.rating ?? undefined,
    favorite: draft.favorite,
    coverColor: draft.color,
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

function textOrUndefined(text: string): string | undefined {
  const trimmed = text.trim();
  return trimmed ? trimmed : undefined;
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
