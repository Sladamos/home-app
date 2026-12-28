import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  OrganizerTrashedWarrantyView,
  OrganizerWarrantyView,
  PutOrganizerWarrantyRequest,
} from '../../api/organizer';
import { PeriodUnit } from '../data/organizer-models';
import { TrashedWarranty, Warranty, WarrantyPlan, WarrantyReminder } from './warranty-models';

const WARRANTIES = '/api/organizer/warranties';
const TRASH = '/api/organizer/warranty-trash';
const BINARY = { 'Content-Type': 'application/octet-stream' };

export interface ProofUpload {
  readonly warrantyId: string;
  readonly id: string;
  readonly name: string;
  readonly content: Blob;
}

@Injectable({ providedIn: 'root' })
export class WarrantyApiService {
  private readonly httpClient = inject(HttpClient);

  warranties(): Observable<readonly Warranty[]> {
    return this.httpClient
      .get<OrganizerWarrantyView[]>(WARRANTIES)
      .pipe(map((views) => views.map((view) => this.warrantyOf(view))));
  }

  trash(): Observable<readonly TrashedWarranty[]> {
    return this.httpClient.get<OrganizerTrashedWarrantyView[]>(TRASH);
  }

  save({ id, boughtOn, reminder, equipmentId, ...plan }: WarrantyPlan): Observable<unknown> {
    const request: PutOrganizerWarrantyRequest = {
      ...plan,
      ...(boughtOn && { boughtOn }),
      ...(equipmentId && { equipmentId }),
      ...(reminder && {
        reminder: { beforeCount: reminder.count, beforeUnit: reminder.unit },
      }),
    };
    return this.httpClient.put(`${WARRANTIES}/${id}`, request);
  }

  addProof({ warrantyId, id, name, content }: ProofUpload): Observable<unknown> {
    const url = this.proofUrl(warrantyId, id);
    return this.httpClient.put(url, content, { headers: BINARY, params: { name } });
  }

  removeProof(warrantyId: string, id: string): Observable<unknown> {
    return this.httpClient.delete(this.proofUrl(warrantyId, id));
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

  private warrantyOf(view: OrganizerWarrantyView): Warranty {
    const { id, name, shop, description, validUntil } = view;
    const boughtOn = view.boughtOn ?? '';
    const equipmentId = view.equipmentId ?? '';
    const proofs = view.proofs.map((proof) => ({ ...proof, url: this.proofUrl(id, proof.id) }));
    const reminder = this.reminderOf(view);
    const facts = { id, name, shop, description, boughtOn, validUntil, equipmentId };
    return { ...facts, reminder, proofs };
  }

  private reminderOf({ reminder }: OrganizerWarrantyView): WarrantyReminder | null {
    return reminder
      ? {
          before: { count: reminder.beforeCount, unit: reminder.beforeUnit as PeriodUnit },
          day: reminder.day,
        }
      : null;
  }

  private proofUrl(warrantyId: string, proofId: string): string {
    return `${WARRANTIES}/${warrantyId}/proofs/${proofId}`;
  }
}
