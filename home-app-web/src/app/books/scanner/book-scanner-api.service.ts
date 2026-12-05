import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ScanSessionView, ScannerStatus, StartedScanSessionResponse } from '../data/book-models';

const SCANNER = '/api/books/scanner';
const SESSIONS = `${SCANNER}/sessions`;

@Injectable({ providedIn: 'root' })
export class BookScannerApiService {
  private readonly http = inject(HttpClient);

  scannerStatus(): Observable<ScannerStatus> {
    return this.http.get<ScannerStatus>(SCANNER);
  }

  startSession(sessionId: string): Observable<StartedScanSessionResponse> {
    return this.http.put<StartedScanSessionResponse>(`${SESSIONS}/${sessionId}`, null);
  }

  session(sessionId: string): Observable<ScanSessionView> {
    return this.http.get<ScanSessionView>(`${SESSIONS}/${sessionId}`);
  }

  forgetBook(sessionId: string, isbn: string): Observable<void> {
    return this.http.delete<void>(`${SESSIONS}/${sessionId}/books/${encodeURIComponent(isbn)}`);
  }

  endSession(sessionId: string): Observable<void> {
    return this.http.delete<void>(`${SESSIONS}/${sessionId}`);
  }
}
