import { Injectable, inject, signal } from '@angular/core';
import { Observable, of } from 'rxjs';
import { map, tap } from 'rxjs/operators';
import { BookApiService } from '../data/book-api.service';
import { SeriesView } from '../data/book-models';
import { BookDraft, splitList } from '../dialog/book-draft';

export function seriesKey(name: string): string {
  return name.trim().replace(/\s+/g, ' ').toLowerCase();
}

@Injectable({ providedIn: 'root' })
export class BookSeriesService {
  private readonly bookApiService = inject(BookApiService);

  readonly series = signal<SeriesView[]>([]);

  load(): void {
    this.bookApiService.allSeries().subscribe({
      next: (series) => this.series.set(series),
      error: () => this.series.set([]),
    });
  }

  named(name: string): SeriesView | undefined {
    const key = seriesKey(name);
    return key ? this.series().find((series) => seriesKey(series.name ?? '') === key) : undefined;
  }

  byId(id: string | null): SeriesView | undefined {
    return id ? this.series().find((series) => series.id === id) : undefined;
  }

  withSeriesId(draft: BookDraft): Observable<BookDraft> {
    const series = draft.series;
    if (!series.name.trim() || series.id) {
      return of(draft);
    }
    const known = this.named(series.name);
    if (known?.id) {
      return of({ ...draft, series: { ...series, id: known.id } });
    }
    const id = crypto.randomUUID();
    return this.bookApiService.putSeries(id, series.name.trim(), splitList(draft.genres)).pipe(
      tap(() => this.load()),
      map(() => ({ ...draft, series: { ...series, id } })),
    );
  }
}
