import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  ScanSessionView,
  ScannerStatus,
  StartScanSessionRequest,
  StartedScanSessionResponse,
} from '../data/book-models';

const SCANNER = '/api/books/scanner';
const SESSIONS = `${SCANNER}/sessions`;

@Injectable({ providedIn: 'root' })
export class BookScannerApiService {
  private readonly http = inject(HttpClient);

  scannerStatus(): Observable<ScannerStatus> {
    return this.http.get<ScannerStatus>(SCANNER);
  }

  startSession(
    sessionId: string,
    coverFor: string | null = null,
  ): Observable<StartedScanSessionResponse> {
    const request: StartScanSessionRequest | null = coverFor ? { coverFor } : null;
    return this.http.put<StartedScanSessionResponse>(`${SESSIONS}/${sessionId}`, request);
  }

  coverUrl(sessionId: string, isbn: string): string {
    return `${SESSIONS}/${sessionId}/covers/${encodeURIComponent(isbn)}`;
  }

  cover(sessionId: string, isbn: string): Observable<Blob> {
    return this.http.get(this.coverUrl(sessionId, isbn), { responseType: 'blob' });
  }

  bookCover(sessionId: string): Observable<Blob> {
    return this.http.get(`${SESSIONS}/${sessionId}/book-cover`, { responseType: 'blob' });
  }

  forgetBookCover(sessionId: string): Observable<void> {
    return this.http.delete<void>(`${SESSIONS}/${sessionId}/book-cover`);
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
