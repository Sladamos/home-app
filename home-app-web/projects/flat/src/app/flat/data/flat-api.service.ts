import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  FlatInvitationView,
  PatchFlatRequest,
  PutFlatConnectionRequest,
  PutFlatRequest,
  PutFlatRequirementRequest,
  PutOwnFurnitureRequest,
} from '../../api/flat';
import { FlatPlan, OwnFurniture } from '../plan/plan-models';
import {
  BackupSummary,
  Flat,
  Purchase,
  Requirement,
  Sharing,
  TrashedFlat,
  VisitAnswer,
} from './flat-models';

const API = '/api/flat';
const BINARY = { 'Content-Type': 'application/octet-stream' };

export type PhotoPurpose = 'GALLERY' | 'FLOOR_PLAN';

export interface NewPhoto {
  readonly id: string;
  readonly flatId: string;
  readonly purpose: PhotoPurpose;
  readonly file: Blob;
}

export interface FlatBackupFile {
  readonly name: string;
  readonly content: Blob;
}

@Injectable({ providedIn: 'root' })
export class FlatApiService {
  private readonly httpClient = inject(HttpClient);

  flats(): Observable<readonly Flat[]> {
    return this.httpClient.get<Flat[]>(`${API}/flats`);
  }

  trash(): Observable<readonly TrashedFlat[]> {
    return this.httpClient.get<TrashedFlat[]>(`${API}/trash`);
  }

  requirements(): Observable<readonly Requirement[]> {
    return this.httpClient.get<Requirement[]>(`${API}/requirements`);
  }

  purchase(): Observable<Purchase> {
    return this.httpClient.get<Purchase>(`${API}/purchase`);
  }

  ownFurniture(): Observable<readonly OwnFurniture[]> {
    return this.httpClient.get<OwnFurniture[]>(`${API}/own-furniture`);
  }

  sharing(): Observable<Sharing> {
    return this.httpClient.get<Sharing>(`${API}/sharing`);
  }

  saveFlat(id: string, request: PutFlatRequest): Observable<unknown> {
    return this.httpClient.put(`${API}/flats/${id}`, request);
  }

  changeFlat(id: string, request: PatchFlatRequest): Observable<unknown> {
    return this.httpClient.patch(`${API}/flats/${id}`, request);
  }

  rate(id: string, stars: number): Observable<unknown> {
    return this.httpClient.put(`${API}/flats/${id}/rating`, { stars });
  }

  answer(id: string, question: string, answer: VisitAnswer | null): Observable<unknown> {
    const address = `${API}/flats/${id}/checks/${question}`;
    return answer ? this.httpClient.put(address, { answer }) : this.httpClient.delete(address);
  }

  addPhoto({ id, flatId, purpose, file }: NewPhoto): Observable<unknown> {
    return this.httpClient.put(`${API}/flats/${flatId}/photos/${id}`, file, {
      headers: BINARY,
      params: { purpose },
    });
  }

  removePhoto(id: string): Observable<unknown> {
    return this.httpClient.delete(`${API}/photos/${id}`);
  }

  plan(flatId: string): Observable<FlatPlan> {
    return this.httpClient.get<FlatPlan>(`${API}/flats/${flatId}/plan`);
  }

  savePlan(flatId: string, plan: FlatPlan): Observable<FlatPlan> {
    return this.httpClient.put<FlatPlan>(`${API}/flats/${flatId}/plan`, plan);
  }

  saveOwnFurniture({ id, ...furniture }: OwnFurniture): Observable<unknown> {
    const request: PutOwnFurnitureRequest = furniture;
    return this.httpClient.put(`${API}/own-furniture/${id}`, request);
  }

  removeOwnFurniture(id: string): Observable<unknown> {
    return this.httpClient.delete(`${API}/own-furniture/${id}`);
  }

  saveRequirement({ criterion, ...requirement }: Requirement): Observable<unknown> {
    const request: PutFlatRequirementRequest = requirement;
    return this.httpClient.put(`${API}/requirements/${criterion}`, request);
  }

  savePurchase(purchase: Purchase): Observable<unknown> {
    return this.httpClient.put(`${API}/purchase`, purchase);
  }

  moveToTrash(id: string): Observable<unknown> {
    return this.httpClient.put(`${API}/trash/${id}`, null);
  }

  restoreFromTrash(id: string): Observable<unknown> {
    return this.httpClient.delete(`${API}/trash/${id}`);
  }

  emptyTrash(): Observable<unknown> {
    return this.httpClient.delete(`${API}/trash`);
  }

  invite(name: string): Observable<string> {
    return this.httpClient
      .put<FlatInvitationView>(`${API}/sharing/invitation`, { name })
      .pipe(map(({ code }) => code));
  }

  takeInvitationBack(): Observable<Sharing> {
    return this.httpClient.delete<Sharing>(`${API}/sharing/invitation`);
  }

  connect(request: PutFlatConnectionRequest): Observable<Sharing> {
    return this.httpClient.put<Sharing>(`${API}/sharing/connection`, request);
  }

  disconnect(): Observable<Sharing> {
    return this.httpClient.delete<Sharing>(`${API}/sharing/connection`);
  }

  downloadBackup(): Observable<FlatBackupFile> {
    return this.httpClient.get(`${API}/backup`, { observe: 'response', responseType: 'blob' }).pipe(
      map((response) => {
        const disposition = response.headers.get('Content-Disposition') ?? '';
        const name = /filename="([^"]+)"/.exec(disposition)?.[1] ?? 'flat-backup.zip';
        return { name, content: response.body ?? new Blob() };
      }),
    );
  }

  backupSummary(file: Blob): Observable<BackupSummary> {
    return this.httpClient.post<BackupSummary>(`${API}/backup/summary`, file, { headers: BINARY });
  }

  restoreBackup(file: Blob): Observable<unknown> {
    return this.httpClient.put(`${API}/backup`, file, { headers: BINARY });
  }
}
