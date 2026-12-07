import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { BookDraft, emptyDraft } from '../dialog/book-draft';
import { BookSeriesService, seriesKey } from './book-series.service';

describe('BookSeriesService', () => {
  let bookSeriesService: BookSeriesService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    bookSeriesService = TestBed.inject(BookSeriesService);
    http = TestBed.inject(HttpTestingController);
    bookSeriesService.load();
    http
      .expectOne('/api/books/series')
      .flush([{ id: 's1', name: 'Wiedźmin', mainGenres: ['Fantasy'], books: 2 }]);
  });

  afterEach(() => http.verify());

  function draftInSeries(name: string, id = ''): BookDraft {
    const draft = emptyDraft('#1c4d2e');
    return { ...draft, genres: 'Fantasy, Klasyka', series: { ...draft.series, id, name } };
  }

  it('compares series names the way the library does', () => {
    expect(seriesKey('  Saga   o WIEDŹMINIE ')).toBe('saga o wiedźminie');
    expect(bookSeriesService.named(' wiedźmin ')?.id).toBe('s1');
    expect(bookSeriesService.named('')).toBeUndefined();
    expect(bookSeriesService.byId('s1')?.name).toBe('Wiedźmin');
  });

  it('leaves a draft alone when it has no series or knows its id', () => {
    const results: BookDraft[] = [];
    const noSeries = emptyDraft('#1c4d2e');
    const known = draftInSeries('Wiedźmin', 's1');

    bookSeriesService.withSeriesId(noSeries).subscribe((draft) => results.push(draft));
    bookSeriesService.withSeriesId(known).subscribe((draft) => results.push(draft));
    bookSeriesService
      .withSeriesId(draftInSeries('WIEDŹMIN'))
      .subscribe((draft) => results.push(draft));

    expect(results[0]).toBe(noSeries);
    expect(results[1]).toBe(known);
    expect(results[2].series.id).toBe('s1');
  });

  it('creates a new series with the book genres before the book is saved', () => {
    let saved: BookDraft | undefined;

    bookSeriesService.withSeriesId(draftInSeries(' Diuna ')).subscribe((draft) => (saved = draft));

    const put = http.expectOne((request) => request.url.startsWith('/api/books/series/'));
    expect(put.request.method).toBe('PUT');
    expect(put.request.body).toEqual({ name: 'Diuna', mainGenres: ['Fantasy', 'Klasyka'] });
    put.flush({});
    http.expectOne('/api/books/series').flush([]);
    expect(saved?.series.id).toBe(put.request.url.split('/').at(-1));
  });
});
