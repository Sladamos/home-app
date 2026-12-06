import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { PutReadingChallengeRequest, ReadingStatisticsView } from '../../api/books';

export type ReadingPace = NonNullable<ReadingStatisticsView['pace']>;

const STATISTICS = '/api/books/statistics';

@Injectable({ providedIn: 'root' })
export class StatisticsApiService {
  private readonly http = inject(HttpClient);

  statistics(year: number | null): Observable<ReadingStatisticsView> {
    const params = year === null ? new HttpParams() : new HttpParams().set('year', year);
    return this.http.get<ReadingStatisticsView>(STATISTICS, { params });
  }

  setChallenge(year: number, challenge: PutReadingChallengeRequest): Observable<void> {
    return this.http.put<void>(`${STATISTICS}/challenges/${year}`, challenge);
  }

  chooseMonthBook(month: string, bookId: string): Observable<void> {
    return this.http.put<void>(`${STATISTICS}/awards/months/${month}`, { bookId });
  }

  chooseYearBook(year: number, bookId: string): Observable<void> {
    return this.http.put<void>(`${STATISTICS}/awards/years/${year}`, { bookId });
  }

  changePace(pace: ReadingPace): Observable<void> {
    return this.http.put<void>(`${STATISTICS}/reading-pace`, { pace });
  }
}
