import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import {
  BookBackupFormat,
  BookBackupLanguage,
  BookBackupChangesResponse,
  BookBackupRestoreResponse,
  BookLookup,
  BookShelfPage,
  BookShelfQuery,
  BookShelvesView,
  BookView,
  GenreView,
  PublisherView,
  IsbnCandidates,
  IsbnCandidatesQuery,
  BookPatch,
  PutBookRequest,
  SeriesView,
  ShelfFilterOptions,
  TrashedBook,
} from './book-models';

const BOOKS = '/api/books';
const SERIES = `${BOOKS}/series`;
const GENRES = `${BOOKS}/genres`;
const PUBLISHERS = `${BOOKS}/publishers`;
const FILTER_OPTIONS = `${BOOKS}/filter-options`;
const ISBN_LOOKUPS = `${BOOKS}/isbn-lookups`;
export const SHELF_PAGE_SIZE = 12;
export const WHOLE_SERIES_SIZE = 100;
export const MOST_SHELF_PAGES_AT_ONCE = 83;

export interface SeriesChange {
  readonly name?: string;
  readonly mainGenres?: string[];
  readonly parts?: string[][];
  readonly unnumbered?: string[];
}

export interface BookBackupRequest {
  format: BookBackupFormat;
  language: BookBackupLanguage;
}

export interface BookBackupFile {
  readonly name: string;
  readonly content: Blob;
}

@Injectable({ providedIn: 'root' })
export class BookApiService {
  private readonly http = inject(HttpClient);

  shelfPage(query: BookShelfQuery): Observable<BookShelfPage> {
    const { reading, color, binding, language, series } = query.filters;
    let params = new HttpParams()
      .set('shelf', query.shelf)
      .set('search', query.search)
      .set('sort', query.sort)
      .set('page', query.page)
      .set('size', query.size);
    if (reading) {
      params = params.set('reading', reading);
    }
    if (color) {
      params = params.set('color', color);
    }
    if (binding) {
      params = params.set('binding', binding);
    }
    if (language) {
      params = params.set('language', language);
    }
    if (series) {
      params = params.set('series', series);
    }
    return this.http.get<BookShelfPage>(BOOKS, { params });
  }

  unreadOnShelf(page: number, series: string | null): Observable<BookShelfPage> {
    let params = new HttpParams()
      .set('shelf', 'ON_SHELF')
      .set('search', '')
      .set('sort', 'TITLE')
      .set('reading', 'NOT_READ')
      .set('page', page)
      .set('size', WHOLE_SERIES_SIZE);
    if (series) {
      params = params.set('series', series);
    }
    return this.http.get<BookShelfPage>(BOOKS, { params });
  }

  genres(): Observable<GenreView[]> {
    return this.http.get<GenreView[]>(GENRES);
  }

  publishers(): Observable<string[]> {
    return this.http.get<string[]>(PUBLISHERS);
  }

  publisherUsage(): Observable<PublisherView[]> {
    return this.http.get<PublisherView[]>(`${PUBLISHERS}/usage`);
  }

  renamePublisher(from: string, to: string): Observable<void> {
    return this.http.patch<void>(PUBLISHERS, { from, to });
  }

  filterOptions(): Observable<ShelfFilterOptions> {
    return this.http.get<ShelfFilterOptions>(FILTER_OPTIONS);
  }

  changeReadingFactor(id: string, factor: number): Observable<void> {
    return this.http.put<void>(`${GENRES}/${id}/reading-factor`, { factor });
  }

  isbnCandidates(query: IsbnCandidatesQuery): Observable<IsbnCandidates> {
    let params = new HttpParams();
    for (const [name, value] of Object.entries(query)) {
      if (value !== undefined && value !== '') {
        params = params.set(name, value);
      }
    }
    return this.http.get<IsbnCandidates>(ISBN_LOOKUPS, { params });
  }

  lookUpIsbn(isbn: string): Observable<BookLookup> {
    return this.http.get<BookLookup>(`${ISBN_LOOKUPS}/${encodeURIComponent(isbn.trim())}`);
  }

  lookupCoverUrl(isbn: string, cover: string): string {
    return `${ISBN_LOOKUPS}/${encodeURIComponent(isbn.trim())}/covers/${encodeURIComponent(cover)}`;
  }

  lookupCover(isbn: string, cover: string): Observable<Blob> {
    return this.http.get(this.lookupCoverUrl(isbn, cover), { responseType: 'blob' });
  }

  linkedCover(link: string): Observable<Blob> {
    return this.http.get(`${BOOKS}/linked-covers`, { params: { link }, responseType: 'blob' });
  }

  renameGenre(id: string, name: string): Observable<void> {
    return this.http.patch<void>(`${GENRES}/${id}`, { name });
  }

  mergeGenre(id: string, into: string): Observable<void> {
    return this.http.put<void>(`${GENRES}/${id}/merged-into/${into}`, null);
  }

  allSeries(): Observable<SeriesView[]> {
    return this.http.get<SeriesView[]>(SERIES);
  }

  putSeries(id: string, name: string, mainGenres: string[]): Observable<SeriesView> {
    return this.http.put<SeriesView>(`${SERIES}/${id}`, { name, mainGenres });
  }

  patchSeries(id: string, change: SeriesChange): Observable<SeriesView> {
    return this.http.patch<SeriesView>(`${SERIES}/${id}`, change);
  }

  shelves(): Observable<BookShelvesView> {
    return this.http.get<BookShelvesView>(`${BOOKS}/shelves`);
  }

  book(id: string): Observable<BookView> {
    return this.http.get<BookView>(`${BOOKS}/${id}`);
  }

  putBook(id: string, request: PutBookRequest): Observable<BookView> {
    return this.http.put<BookView>(`${BOOKS}/${id}`, request);
  }

  patchBook(id: string, request: BookPatch): Observable<BookView> {
    return this.http.patch<BookView>(`${BOOKS}/${id}`, request);
  }

  duplicateBook(duplicateId: string, sourceId: string): Observable<BookView> {
    return this.http.put<BookView>(`${BOOKS}/${duplicateId}/duplicate-of/${sourceId}`, null);
  }

  moveToTrash(id: string): Observable<void> {
    return this.http.put<void>(`${BOOKS}/${id}/trash`, null);
  }

  restoreFromTrash(id: string): Observable<void> {
    return this.http.delete<void>(`${BOOKS}/${id}/trash`);
  }

  trash(): Observable<TrashedBook[]> {
    return this.http.get<TrashedBook[]>(`${BOOKS}/trash`);
  }

  emptyTrash(): Observable<void> {
    return this.http.delete<void>(`${BOOKS}/trash`);
  }

  changeCover(id: string, image: Blob): Observable<void> {
    return this.http.put<void>(`${BOOKS}/${id}/cover`, image, {
      headers: { 'Content-Type': image.type || 'image/jpeg' },
    });
  }

  removeCover(id: string): Observable<void> {
    return this.http.delete<void>(`${BOOKS}/${id}/cover`);
  }

  coverThumbnailUrl(coverId: string): string {
    return `${BOOKS}/covers/${coverId}/thumbnail`;
  }

  fullCoverUrl(coverId: string): string {
    return `${BOOKS}/covers/${coverId}/full`;
  }

  downloadBackup(request: BookBackupRequest): Observable<BookBackupFile> {
    const params = new HttpParams().set('format', request.format).set('language', request.language);
    return this.http
      .get(`${BOOKS}/backup`, { params, observe: 'response', responseType: 'blob' })
      .pipe(
        map((response) => ({
          name: this.fileNameOf(response.headers.get('Content-Disposition')),
          content: response.body ?? new Blob(),
        })),
      );
  }

  backupChanges(file: Blob): Observable<BookBackupChangesResponse> {
    return this.http.post<BookBackupChangesResponse>(`${BOOKS}/backup/changes`, file, {
      headers: { 'Content-Type': 'application/octet-stream' },
    });
  }

  restoreBackup(file: Blob): Observable<BookBackupRestoreResponse> {
    return this.http.put<BookBackupRestoreResponse>(`${BOOKS}/backup`, file, {
      headers: { 'Content-Type': 'application/octet-stream' },
    });
  }

  private fileNameOf(contentDisposition: string | null): string {
    const fileName = /filename="?([^";]+)"?/.exec(contentDisposition ?? '');
    return fileName?.[1] ?? 'books-backup.zip';
  }
}
