import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PhonePairingView, PhonesView, StartedPhonePairing } from './phone-models';

const PHONES = '/api/core/phones';
const PAIRINGS = '/api/core/phone-pairings';

@Injectable({ providedIn: 'root' })
export class PhoneApiService {
  private readonly http = inject(HttpClient);

  phones(): Observable<PhonesView> {
    return this.http.get<PhonesView>(PHONES);
  }

  disconnect(phoneId: string): Observable<void> {
    return this.http.delete<void>(`${PHONES}/${phoneId}`);
  }

  startPairing(pairingId: string): Observable<StartedPhonePairing> {
    return this.http.put<StartedPhonePairing>(`${PAIRINGS}/${pairingId}`, null);
  }

  pairing(pairingId: string): Observable<PhonePairingView> {
    return this.http.get<PhonePairingView>(`${PAIRINGS}/${pairingId}`);
  }

  confirmPairing(pairingId: string): Observable<void> {
    return this.http.put<void>(`${PAIRINGS}/${pairingId}/confirmation`, null);
  }

  cancelPairing(pairingId: string): Observable<void> {
    return this.http.delete<void>(`${PAIRINGS}/${pairingId}`);
  }
}
