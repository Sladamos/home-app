import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  SportBackupSummaryView,
  SportBloodPressureView,
  SportSwimView,
  SportTrashedBloodPressureView,
  SportTrashedSwimView,
  SportTrashedWeightView,
  SportWeightView,
} from '../../api/sport';
import {
  BackupSummary,
  BloodPressure,
  BloodPressurePlan,
  InTrash,
  SportBackupFile,
  Swim,
  SwimPlan,
  Weight,
  WeightPlan,
} from './sport-models';

const API = '/api/sport';
const BINARY = new HttpHeaders({ 'Content-Type': 'application/octet-stream' });

export type SportKind = 'swim' | 'weight' | 'bloodPressure';

const TRASH_ADDRESSES: Readonly<Record<SportKind, string>> = {
  swim: `${API}/swim-trash`,
  weight: `${API}/weight-trash`,
  bloodPressure: `${API}/blood-pressure-trash`,
};

@Injectable({ providedIn: 'root' })
export class SportApiService {
  private readonly httpClient = inject(HttpClient);

  swims(): Observable<readonly Swim[]> {
    const views = this.httpClient.get<SportSwimView[]>(`${API}/swims`);
    return views.pipe(map((list) => list.map((view) => this.swimOf(view))));
  }

  swimTrash(): Observable<readonly InTrash<Swim>[]> {
    const views = this.httpClient.get<SportTrashedSwimView[]>(TRASH_ADDRESSES.swim);
    return views.pipe(
      map((list) =>
        list.map(({ trashedOn, purgedOn, ...view }) => ({
          entry: this.swimOf({ ...view, note: '' }),
          trashedOn,
          purgedOn,
        })),
      ),
    );
  }

  addSwim(id: string, plan: SwimPlan): Observable<unknown> {
    return this.httpClient.put(`${API}/swims/${id}`, this.swimRequestOf(plan));
  }

  changeSwim(id: string, plan: SwimPlan): Observable<unknown> {
    return this.httpClient.patch(`${API}/swims/${id}`, this.swimRequestOf(plan));
  }

  weights(): Observable<readonly Weight[]> {
    return this.httpClient.get<SportWeightView[]>(`${API}/weights`);
  }

  weightTrash(): Observable<readonly InTrash<Weight>[]> {
    const views = this.httpClient.get<SportTrashedWeightView[]>(TRASH_ADDRESSES.weight);
    return views.pipe(
      map((list) =>
        list.map(({ trashedOn, purgedOn, ...entry }) => ({ entry, trashedOn, purgedOn })),
      ),
    );
  }

  addWeight(id: string, plan: WeightPlan): Observable<unknown> {
    return this.httpClient.put(`${API}/weights/${id}`, plan);
  }

  changeWeight(id: string, plan: WeightPlan): Observable<unknown> {
    return this.httpClient.patch(`${API}/weights/${id}`, plan);
  }

  bloodPressures(): Observable<readonly BloodPressure[]> {
    const views = this.httpClient.get<SportBloodPressureView[]>(`${API}/blood-pressures`);
    return views.pipe(map((list) => list.map((view) => this.bloodPressureOf(view))));
  }

  bloodPressureTrash(): Observable<readonly InTrash<BloodPressure>[]> {
    const views = this.httpClient.get<SportTrashedBloodPressureView[]>(
      TRASH_ADDRESSES.bloodPressure,
    );
    return views.pipe(
      map((list) =>
        list.map(({ trashedOn, purgedOn, ...view }) => ({
          entry: this.bloodPressureOf(view),
          trashedOn,
          purgedOn,
        })),
      ),
    );
  }

  addBloodPressure(id: string, plan: BloodPressurePlan): Observable<unknown> {
    return this.httpClient.put(`${API}/blood-pressures/${id}`, this.bloodPressureRequestOf(plan));
  }

  changeBloodPressure(id: string, plan: BloodPressurePlan): Observable<unknown> {
    const request = this.bloodPressureRequestOf(plan);
    return this.httpClient.patch(`${API}/blood-pressures/${id}`, request);
  }

  moveToTrash(kind: SportKind, id: string): Observable<unknown> {
    return this.httpClient.put(`${TRASH_ADDRESSES[kind]}/${id}`, null);
  }

  restore(kind: SportKind, id: string): Observable<unknown> {
    return this.httpClient.delete(`${TRASH_ADDRESSES[kind]}/${id}`);
  }

  emptyTrash(kind: SportKind): Observable<unknown> {
    return this.httpClient.delete(TRASH_ADDRESSES[kind]);
  }

  downloadBackup(): Observable<SportBackupFile> {
    return this.httpClient.get(`${API}/backup`, { observe: 'response', responseType: 'blob' }).pipe(
      map((response) => {
        const disposition = response.headers.get('Content-Disposition') ?? '';
        const name = /filename="([^"]+)"/.exec(disposition)?.[1] ?? 'sport-backup.zip';
        return { name, content: response.body ?? new Blob() };
      }),
    );
  }

  backupSummary(file: Blob): Observable<BackupSummary> {
    return this.httpClient.post<SportBackupSummaryView>(`${API}/backup/summary`, file, {
      headers: BINARY,
    });
  }

  restoreBackup(file: Blob): Observable<unknown> {
    return this.httpClient.put(`${API}/backup`, file, { headers: BINARY });
  }

  private swimOf(view: SportSwimView): Swim {
    const { id, day, place, effort, style, note } = view;
    return {
      id,
      day,
      place: place.name,
      poolLength: place.poolLength ?? null,
      distance: effort.distance,
      durationSeconds: effort.durationSeconds,
      style,
      note,
    };
  }

  private swimRequestOf(plan: SwimPlan): object {
    const { day, place, poolLength, distance, durationSeconds, style, note } = plan;
    return {
      day,
      place: { name: place, poolLength },
      effort: { distance, durationSeconds },
      style,
      note,
    };
  }

  private bloodPressureOf(view: SportBloodPressureView): BloodPressure {
    const { id, measuredAt, reading } = view;
    const { systolic, diastolic, pulse } = reading;
    return { id, measuredAt, systolic, diastolic, pulse: pulse ?? null };
  }

  private bloodPressureRequestOf(plan: BloodPressurePlan): object {
    const { measuredAt, systolic, diastolic, pulse } = plan;
    return { measuredAt, reading: { systolic, diastolic, pulse } };
  }
}
