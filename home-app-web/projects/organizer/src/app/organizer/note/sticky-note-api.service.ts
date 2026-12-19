import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  OrganizerStickyNoteView,
  OrganizerTrashedStickyNoteView,
  PutOrganizerStickyNoteOrderRequest,
  PutOrganizerStickyNoteRequest,
} from '../../api/organizer';
import { StickyNote, StickyNotePlan, TrashedStickyNote } from './note-models';

const NOTES = '/api/organizer/sticky-notes';
const ORDER = '/api/organizer/sticky-note-order';
const TRASH = '/api/organizer/sticky-note-trash';

@Injectable({ providedIn: 'root' })
export class StickyNoteApiService {
  private readonly httpClient = inject(HttpClient);

  notes(): Observable<readonly StickyNote[]> {
    return this.httpClient.get<OrganizerStickyNoteView[]>(NOTES);
  }

  trash(): Observable<readonly TrashedStickyNote[]> {
    return this.httpClient.get<OrganizerTrashedStickyNoteView[]>(TRASH);
  }

  save({ id, text, colour }: StickyNotePlan): Observable<unknown> {
    const request: PutOrganizerStickyNoteRequest = { text, colour };
    return this.httpClient.put(`${NOTES}/${id}`, request);
  }

  order(noteIds: readonly string[]): Observable<unknown> {
    const request: PutOrganizerStickyNoteOrderRequest = { noteIds: [...noteIds] };
    return this.httpClient.put(ORDER, request);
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
