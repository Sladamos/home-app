import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { BookShelfPage, BookSummary, NO_SHELF_FILTERS } from '../data/book-models';
import { ShelfService } from './shelf.service';

function booksNamed(...titles: string[]): BookSummary[] {
  return titles.map((title) => ({ id: title, title }));
}

function page(books: BookSummary[], pageNumber: number, totalPages: number): BookShelfPage {
  return {
    entries: books.map((book) => ({ book })),
    page: pageNumber,
    size: 12,
    totalBooks: 14,
    totalPages,
  };
}

describe('ShelfService', () => {
  let shelfService: ShelfService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    shelfService = TestBed.inject(ShelfService);
    http = TestBed.inject(HttpTestingController);
  });

  afterEach(() => http.verify());

  function answerShelves(): void {
    http.expectOne('/api/books/series').flush([]);
    http.expectOne('/api/books/filter-options').flush({ colors: [], bindings: [], languages: [] });
    http.expectOne('/api/books/shelves').flush({
      shelves: [
        { shelf: 'ALL', books: 14 },
        { shelf: 'WISHLIST', books: 2 },
      ],
      readingCounts: [
        { reading: 'FINISHED', books: 9 },
        { reading: 'NOT_FINISHED', books: 4 },
      ],
      currentlyReading: booksNamed('Solaris'),
      trashedBooks: 3,
    });
  }

  it('loads the first page and the shelf counts', () => {
    shelfService.refresh();
    answerShelves();
    const request = http.expectOne((candidate) => candidate.url === '/api/books');
    expect(request.request.params.toString()).toBe('shelf=ALL&search=&sort=TITLE&page=0&size=12');
    request.flush(page(booksNamed('A', 'B'), 0, 2));

    expect(shelfService.books().map((book) => book.title)).toEqual(['A', 'B']);
    expect(shelfService.loading()).toBe(false);
    expect(shelfService.hasMore()).toBe(true);
    expect(shelfService.countOf('WISHLIST')).toBe(2);
    expect(shelfService.countOf('LENT_TO')).toBe(0);
    expect(shelfService.trashedBooks()).toBe(3);
    expect(shelfService.currentlyReading().map((book) => book.title)).toEqual(['Solaris']);
  });

  it('counts the read and unread books', () => {
    expect(shelfService.readingCountOf('FINISHED')).toBe(0);

    shelfService.refresh();
    answerShelves();
    http.expectOne((candidate) => candidate.url === '/api/books').flush(page([], 0, 0));

    expect(shelfService.readingCountOf('FINISHED')).toBe(9);
    expect(shelfService.readingCountOf('NOT_FINISHED')).toBe(4);
    expect(shelfService.readingCountOf('FAVORITE')).toBe(0);
  });

  it('shows the unread books outside the wishlist and drops the other filters', () => {
    shelfService.changeFilters({ color: 'BLUE' });
    http.expectOne((candidate) => candidate.url === '/api/books').flush(page([], 0, 0));

    shelfService.chooseReading('NOT_FINISHED');

    const request = http.expectOne((candidate) => candidate.url === '/api/books');
    expect(request.request.params.toString()).toBe(
      'shelf=EXCEPT_WISHLIST&search=&sort=TITLE&page=0&size=12&reading=NOT_FINISHED',
    );
    request.flush(page(booksNamed('Lalka'), 0, 1));
    expect(shelfService.readingChosen('NOT_FINISHED')).toBe(true);
    expect(shelfService.readingChosen('FINISHED')).toBe(false);
  });

  it('stops showing a reading choice once another shelf is chosen', () => {
    shelfService.chooseReading('FINISHED');
    http.expectOne((candidate) => candidate.url === '/api/books').flush(page([], 0, 0));

    shelfService.choose('ALL');
    http.expectOne((candidate) => candidate.url === '/api/books').flush(page([], 0, 0));

    expect(shelfService.readingChosen('FINISHED')).toBe(false);
  });

  it('shows all books without any filter left from before', () => {
    shelfService.chooseReading('NOT_FINISHED');
    http.expectOne((candidate) => candidate.url === '/api/books').flush(page([], 0, 0));
    shelfService.changeFilters({ binding: 'HARDCOVER' });
    http.expectOne((candidate) => candidate.url === '/api/books').flush(page([], 0, 0));

    shelfService.showAllBooks();
    const request = http.expectOne((candidate) => candidate.url === '/api/books');
    request.flush(page([], 0, 0));

    expect(shelfService.shelf()).toBe('ALL');
    expect(shelfService.filters()).toEqual(NO_SHELF_FILTERS);
    expect(request.request.params.has('reading')).toBe(false);
    expect(request.request.params.has('binding')).toBe(false);
  });

  it('knows which series its books were loaded for and asks for the whole series', () => {
    shelfService.changeFilters({ series: 's1' });

    expect(shelfService.loadedSeries()).toBeNull();
    const request = http.expectOne((candidate) => candidate.url === '/api/books');
    expect(request.request.params.get('size')).toBe('100');
    request.flush(page(booksNamed('A'), 0, 1));
    expect(shelfService.loadedSeries()).toBe('s1');
  });

  it('asks only for the chosen filters and clears them again', () => {
    shelfService.changeFilters({ reading: 'FINISHED', color: 'BLUE', language: 'pl' });
    const filtered = http.expectOne((candidate) => candidate.url === '/api/books');
    expect(filtered.request.params.toString()).toBe(
      'shelf=ALL&search=&sort=TITLE&page=0&size=12&reading=FINISHED&color=BLUE&language=pl',
    );
    filtered.flush(page(booksNamed('Diuna'), 0, 1));
    expect(shelfService.filtered()).toBe(true);

    shelfService.clearFilters();
    const cleared = http.expectOne((candidate) => candidate.url === '/api/books');
    expect(cleared.request.params.toString()).toBe('shelf=ALL&search=&sort=TITLE&page=0&size=12');
    cleared.flush(page(booksNamed('A'), 0, 1));
    expect(shelfService.filtered()).toBe(false);
  });

  it('appends the next page', () => {
    shelfService.refresh();
    answerShelves();
    http
      .expectOne((candidate) => candidate.url === '/api/books')
      .flush(page(booksNamed('A'), 0, 2));

    shelfService.loadMore();
    const next = http.expectOne((candidate) => candidate.url === '/api/books');
    expect(next.request.params.get('page')).toBe('1');
    next.flush(page(booksNamed('B'), 1, 2));

    expect(shelfService.books().map((book) => book.title)).toEqual(['A', 'B']);
    expect(shelfService.hasMore()).toBe(false);
    shelfService.loadMore();
  });

  it('starts again from the first page when the shelf, search or sort changes', () => {
    shelfService.choose('WISHLIST');
    http
      .expectOne((candidate) => candidate.url === '/api/books')
      .flush(page(booksNamed('A'), 0, 1));

    shelfService.changeSearch('lem');
    shelfService.changeSort('RATING');

    const requests = http.match((candidate) => candidate.url === '/api/books');
    expect(requests[0].cancelled).toBe(true);
    expect(requests[1].request.params.toString()).toBe(
      'shelf=WISHLIST&search=lem&sort=RATING&page=0&size=12',
    );
    requests[1].flush(page(booksNamed('Z'), 0, 1));
    expect(shelfService.books().map((book) => book.title)).toEqual(['Z']);
  });

  it('remembers the problem when the shelf cannot be read', () => {
    shelfService.choose('ALL');
    http
      .expectOne((candidate) => candidate.url === '/api/books')
      .flush({ messageKey: 'book.validation.query' }, { status: 400, statusText: 'Bad Request' });

    expect(shelfService.problem()).toBe('book.validation.query');
    expect(shelfService.loading()).toBe(false);
  });
});
