import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  OrganizerEquipmentView,
  OrganizerTrashedEquipmentView,
  PutOrganizerEquipmentEntryRequest,
  PutOrganizerEquipmentRequest,
  PutOrganizerEquipmentWarrantiesRequest,
} from '../../api/organizer';
import {
  Equipment,
  EquipmentEntry,
  EquipmentPlan,
  ManualFile,
  TrashedEquipment,
} from './equipment-models';

const EQUIPMENT = '/api/organizer/equipment';
const TRASH = '/api/organizer/equipment-trash';
const BINARY = { 'Content-Type': 'application/octet-stream' };

export interface PhotoUpload {
  readonly id: string;
  readonly content: Blob;
}

@Injectable({ providedIn: 'root' })
export class EquipmentApiService {
  private readonly httpClient = inject(HttpClient);

  equipment(): Observable<readonly Equipment[]> {
    return this.httpClient
      .get<OrganizerEquipmentView[]>(EQUIPMENT)
      .pipe(map((views) => views.map((view) => this.equipmentOf(view))));
  }

  trash(): Observable<readonly TrashedEquipment[]> {
    return this.httpClient.get<OrganizerTrashedEquipmentView[]>(TRASH);
  }

  save({ id, boughtOn, manualLink, ...plan }: EquipmentPlan): Observable<unknown> {
    const request: PutOrganizerEquipmentRequest = {
      ...plan,
      ...(boughtOn && { boughtOn }),
      ...(manualLink && { manualLink }),
    };
    return this.httpClient.put(this.address(id), request);
  }

  addPhoto(equipmentId: string, { id, content }: PhotoUpload): Observable<unknown> {
    return this.httpClient.put(this.photoUrl(equipmentId, id), content, { headers: BINARY });
  }

  removePhoto(equipmentId: string, id: string): Observable<unknown> {
    return this.httpClient.delete(this.photoUrl(equipmentId, id));
  }

  addManual(equipmentId: string, { name, content }: ManualFile): Observable<unknown> {
    const options = { headers: BINARY, params: { name } };
    return this.httpClient.put(this.manualUrl(equipmentId), content, options);
  }

  removeManual(equipmentId: string): Observable<unknown> {
    return this.httpClient.delete(this.manualUrl(equipmentId));
  }

  downloadManual(equipmentId: string): Observable<unknown> {
    return this.httpClient.put(`${this.address(equipmentId)}/manual-download`, null);
  }

  pinWarranties(equipmentId: string, warrantyIds: readonly string[]): Observable<unknown> {
    const request: PutOrganizerEquipmentWarrantiesRequest = { warrantyIds: [...warrantyIds] };
    return this.httpClient.put(`${this.address(equipmentId)}/warranties`, request);
  }

  saveEntry(equipmentId: string, { id, day, text }: EquipmentEntry): Observable<unknown> {
    const request: PutOrganizerEquipmentEntryRequest = { day, text };
    return this.httpClient.put(this.entryUrl(equipmentId, id), request);
  }

  removeEntry(equipmentId: string, id: string): Observable<unknown> {
    return this.httpClient.delete(this.entryUrl(equipmentId, id));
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

  manualUrl(equipmentId: string): string {
    return `${this.address(equipmentId)}/manual`;
  }

  private equipmentOf(view: OrganizerEquipmentView): Equipment {
    const { photoId, boughtOn, manual, ...facts } = view;
    const photo = photoId ? { id: photoId, url: this.photoUrl(view.id, photoId) } : null;
    return {
      ...facts,
      boughtOn: boughtOn ?? '',
      photo,
      manual: { link: manual.link ?? '', fileName: manual.fileName ?? '' },
    };
  }

  private address(equipmentId: string): string {
    return `${EQUIPMENT}/${equipmentId}`;
  }

  private photoUrl(equipmentId: string, photoId: string): string {
    return `${this.address(equipmentId)}/photos/${photoId}`;
  }

  private entryUrl(equipmentId: string, entryId: string): string {
    return `${this.address(equipmentId)}/entries/${entryId}`;
  }
}
