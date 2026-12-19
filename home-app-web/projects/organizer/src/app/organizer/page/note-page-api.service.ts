import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  OrganizerFoundNotePageView,
  OrganizerNotePageContentView,
  OrganizerNotePageRevisionView,
  OrganizerNotePageView,
  OrganizerTrashedNotePageView,
  PutOrganizerNotePageContentRequest,
  PutOrganizerNotePagePlaceRequest,
  PutOrganizerNotePageRequest,
} from '../../api/organizer';
import {
  FoundNotePage,
  NotePage,
  NotePageContent,
  NotePagePlace,
  NotePagePlan,
  TrashedNotePage,
} from './note-page-models';

const PAGES = '/api/organizer/note-pages';
const PICTURES = '/api/organizer/note-pictures';
const SEARCH = '/api/organizer/note-search';
const TRASH = '/api/organizer/note-page-trash';
const BINARY = new HttpHeaders({ 'Content-Type': 'application/octet-stream' });

@Injectable({ providedIn: 'root' })
export class NotePageApiService {
  private readonly httpClient = inject(HttpClient);

  pages(): Observable<readonly NotePage[]> {
    return this.httpClient
      .get<OrganizerNotePageView[]>(PAGES)
      .pipe(map((pages) => pages.map((page) => ({ ...page, parentId: page.parentId ?? '' }))));
  }

  trash(): Observable<readonly TrashedNotePage[]> {
    return this.httpClient.get<OrganizerTrashedNotePageView[]>(TRASH);
  }

  add({ id, parentId }: NotePagePlan): Observable<unknown> {
    const request: PutOrganizerNotePageRequest = { parentId: parentId || undefined };
    return this.httpClient.put(`${PAGES}/${id}`, request);
  }

  place({ id, parentId, beforeId }: NotePagePlace): Observable<unknown> {
    const request: PutOrganizerNotePagePlaceRequest = {
      parentId: parentId || undefined,
      beforeId: beforeId || undefined,
    };
    return this.httpClient.put(`${PAGES}/${id}/place`, request);
  }

  pin(id: string): Observable<unknown> {
    return this.httpClient.put(`${PAGES}/${id}/pin`, null);
  }

  unpin(id: string): Observable<unknown> {
    return this.httpClient.delete(`${PAGES}/${id}/pin`);
  }

  content(id: string): Observable<NotePageContent> {
    return this.httpClient.get<OrganizerNotePageContentView>(`${PAGES}/${id}/content`);
  }

  write(id: string, content: NotePageContent): Observable<number> {
    const request: PutOrganizerNotePageContentRequest = content;
    return this.httpClient
      .put<OrganizerNotePageRevisionView>(`${PAGES}/${id}/content`, request)
      .pipe(map(({ revision }) => revision));
  }

  search(text: string): Observable<readonly FoundNotePage[]> {
    return this.httpClient.get<OrganizerFoundNotePageView[]>(SEARCH, { params: { text } });
  }

  addPicture(id: string, content: Blob): Observable<unknown> {
    return this.httpClient.put(this.pictureUrl(id), content, { headers: BINARY });
  }

  pictureUrl(id: string): string {
    return `${PICTURES}/${id}`;
  }

  moveToTrash(id: string): Observable<unknown> {
    return this.httpClient.put(`${TRASH}/${id}`, null);
  }

  restoreFromTrash(id: string): Observable<unknown> {
    return this.httpClient.delete(`${TRASH}/${id}`);
  }

  emptyTrash(): Observable<unknown> {
    return this.httpClient.delete(TRASH);
  }
}
