import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { map } from 'rxjs/operators';
import {
  BookShelfPage,
  BookShelfQuery,
  BookShelvesView,
  BookView,
  PatchBookRequest,
  PutBookRequest,
  TrashedBook,
} from './book-models';

const BOOKS = '/api/books';
export const SHELF_PAGE_SIZE = 12;

export interface BookBackupFile {
  readonly name: string;
  readonly content: Blob;
}

@Injectable({ providedIn: 'root' })
export class BookApiService {
  private readonly http = inject(HttpClient);

  shelfPage(query: BookShelfQuery): Observable<BookShelfPage> {
    const { color, binding, language } = query.filters;
    let params = new HttpParams()
      .set('shelf', query.shelf)
      .set('search', query.search)
      .set('sort', query.sort)
      .set('page', query.page)
      .set('size', SHELF_PAGE_SIZE);
    if (color) {
      params = params.set('color', color);
    }
    if (binding) {
      params = params.set('binding', binding);
    }
    if (language) {
      params = params.set('language', language);
    }
    return this.http.get<BookShelfPage>(BOOKS, { params });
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

  patchBook(id: string, request: PatchBookRequest): Observable<BookView> {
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

  downloadBackup(): Observable<BookBackupFile> {
    return this.http.get(`${BOOKS}/backup`, { observe: 'response', responseType: 'blob' }).pipe(
      map((response) => ({
        name: this.fileNameOf(response.headers.get('Content-Disposition')),
        content: response.body ?? new Blob(),
      })),
    );
  }

  restoreBackup(archive: Blob): Observable<number> {
    return this.http
      .put<{ restoredBooks?: number }>(`${BOOKS}/backup`, archive, {
        headers: { 'Content-Type': 'application/zip' },
      })
      .pipe(map((response) => response.restoredBooks ?? 0));
  }

  private fileNameOf(contentDisposition: string | null): string {
    const fileName = /filename="?([^";]+)"?/.exec(contentDisposition ?? '');
    return fileName?.[1] ?? 'books-backup.zip';
  }
}
