import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  PatchTripCostRequest,
  PatchTripPlaceMarksRequest,
  PatchTripPlaceRequest,
  PatchTripRequest,
  PatchTripStayRequest,
  PutTripCostRequest,
  PutTripPlaceRequest,
  PutTripPlaceSpotRequest,
  PutTripRequest,
  PutTripStayRequest,
  TripsRateView,
} from '../../api/trips';
import {
  BackupSummary,
  Person,
  Seat,
  TrashKind,
  Trashed,
  Trip,
  TripSummary,
  TripsBackupFile,
} from './trips-models';

const API = '/api/trips';
const BINARY = new HttpHeaders({ 'Content-Type': 'application/octet-stream' });

@Injectable({ providedIn: 'root' })
export class TripsApiService {
  private readonly http = inject(HttpClient);

  seat(): Observable<Seat> {
    return this.http.get<Seat>(`${API}/seat`);
  }

  people(): Observable<Person[]> {
    return this.http.get<Person[]>(`${API}/people`);
  }

  trips(): Observable<TripSummary[]> {
    return this.http.get<TripSummary[]>(`${API}/trips`);
  }

  trip(id: string): Observable<Trip> {
    return this.http.get<Trip>(`${API}/trips/${id}`);
  }

  putTrip(id: string, request: PutTripRequest): Observable<Trip> {
    return this.http.put<Trip>(`${API}/trips/${id}`, request);
  }

  patchTrip(id: string, request: PatchTripRequest): Observable<Trip> {
    return this.http.patch<Trip>(`${API}/trips/${id}`, request);
  }

  putPlace(id: string, request: PutTripPlaceRequest): Observable<Trip> {
    return this.http.put<Trip>(`${API}/places/${id}`, request);
  }

  patchPlace(id: string, request: PatchTripPlaceRequest): Observable<Trip> {
    return this.http.patch<Trip>(`${API}/places/${id}`, request);
  }

  movePlace(id: string, request: PutTripPlaceSpotRequest): Observable<Trip> {
    return this.http.put<Trip>(`${API}/places/${id}/spot`, request);
  }

  markPlace(id: string, request: PatchTripPlaceMarksRequest): Observable<Trip> {
    return this.http.patch<Trip>(`${API}/places/${id}/marks`, request);
  }

  putStay(id: string, request: PutTripStayRequest): Observable<Trip> {
    return this.http.put<Trip>(`${API}/stays/${id}`, request);
  }

  patchStay(id: string, request: PatchTripStayRequest): Observable<Trip> {
    return this.http.patch<Trip>(`${API}/stays/${id}`, request);
  }

  putCost(id: string, request: PutTripCostRequest): Observable<Trip> {
    return this.http.put<Trip>(`${API}/costs/${id}`, request);
  }

  patchCost(id: string, request: PatchTripCostRequest): Observable<Trip> {
    return this.http.patch<Trip>(`${API}/costs/${id}`, request);
  }

  rate(currency: string): Observable<TripsRateView> {
    return this.http.get<TripsRateView>(`${API}/rates/${encodeURIComponent(currency)}`);
  }

  trash(): Observable<Trashed[]> {
    return this.http.get<Trashed[]>(`${API}/trash`);
  }

  moveToTrash(kind: TrashKind, id: string): Observable<void> {
    return this.http.put<void>(`${API}/trash/${kind}/${id}`, null);
  }

  restore(kind: TrashKind, id: string): Observable<void> {
    return this.http.delete<void>(`${API}/trash/${kind}/${id}`);
  }

  emptyTrash(): Observable<void> {
    return this.http.delete<void>(`${API}/trash`);
  }

  downloadBackup(): Observable<TripsBackupFile> {
    return this.http.get(`${API}/backup`, { observe: 'response', responseType: 'blob' }).pipe(
      map((response) => ({
        name: this.fileNameOf(response.headers.get('Content-Disposition')),
        content: response.body ?? new Blob(),
      })),
    );
  }

  backupSummary(file: Blob): Observable<BackupSummary> {
    return this.http.post<BackupSummary>(`${API}/backup/summary`, file, { headers: BINARY });
  }

  restoreBackup(file: Blob): Observable<void> {
    return this.http.put<void>(`${API}/backup`, file, { headers: BINARY });
  }

  private fileNameOf(disposition: string | null): string {
    const match = /filename="?([^";]+)"?/.exec(disposition ?? '');
    return match ? match[1] : 'wycieczki.zip';
  }
}
