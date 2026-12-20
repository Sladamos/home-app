import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  OrganizerChecklistView,
  OrganizerTrashedChecklistView,
  PutOrganizerChecklistRequest,
} from '../../api/organizer';
import { Checklist, ChecklistChanges, ChecklistPlan, TrashedChecklist } from './checklist-models';

const LISTS = '/api/organizer/checklists';
const ARCHIVE = '/api/organizer/checklist-archive';
const TRASH = '/api/organizer/checklist-trash';

@Injectable({ providedIn: 'root' })
export class ChecklistApiService {
  private readonly httpClient = inject(HttpClient);

  lists(): Observable<readonly Checklist[]> {
    return this.httpClient.get<OrganizerChecklistView[]>(LISTS);
  }

  trash(): Observable<readonly TrashedChecklist[]> {
    return this.httpClient.get<OrganizerTrashedChecklistView[]>(TRASH);
  }

  save({ id, name, kind, copyOf }: ChecklistPlan): Observable<unknown> {
    const request: PutOrganizerChecklistRequest = { name, kind, copyOf: copyOf ?? undefined };
    return this.httpClient.put(`${LISTS}/${id}`, request);
  }

  changeItems(id: string, items: ChecklistChanges): Observable<Checklist> {
    return this.httpClient.patch<OrganizerChecklistView>(`${LISTS}/${id}`, { items });
  }

  moveToArchive(id: string): Observable<unknown> {
    return this.httpClient.put(`${ARCHIVE}/${id}`, null);
  }

  restoreFromArchive(id: string): Observable<unknown> {
    return this.httpClient.delete(`${ARCHIVE}/${id}`);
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
