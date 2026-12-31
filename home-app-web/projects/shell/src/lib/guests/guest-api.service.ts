import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { GuestCodeView, GuestsView, HostView } from './guest-models';

const GUESTS = '/api/core/guests';
const HOST_CONNECTION = '/api/core/host-connection';

@Injectable({ providedIn: 'root' })
export class GuestApiService {
  private readonly http = inject(HttpClient);

  guests(): Observable<GuestsView> {
    return this.http.get<GuestsView>(GUESTS);
  }

  nameHost(name: string): Observable<GuestsView> {
    return this.http.put<GuestsView>(`${GUESTS}/host`, { name });
  }

  putGuest(guestId: string, name: string, modules: readonly string[]): Observable<GuestsView> {
    return this.http.put<GuestsView>(`${GUESTS}/${guestId}`, { name, modules });
  }

  changeGuest(guestId: string, changes: object): Observable<GuestsView> {
    return this.http.patch<GuestsView>(`${GUESTS}/${guestId}`, changes);
  }

  newCode(guestId: string): Observable<GuestCodeView> {
    return this.http.post<GuestCodeView>(`${GUESTS}/${guestId}/codes`, null);
  }

  removeGuest(guestId: string): Observable<GuestsView> {
    return this.http.delete<GuestsView>(`${GUESTS}/${guestId}`);
  }

  host(): Observable<HostView> {
    return this.http.get<HostView>(HOST_CONNECTION);
  }

  connect(code: string): Observable<HostView> {
    return this.http.put<HostView>(HOST_CONNECTION, { code });
  }

  disconnect(): Observable<HostView> {
    return this.http.delete<HostView>(HOST_CONNECTION);
  }
}
