import { provideHttpClient } from '@angular/common/http';
import {
  HttpTestingController,
  TestRequest,
  provideHttpClientTesting,
} from '@angular/common/http/testing';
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

  it('shows the wishlist and drops the other filters', () => {
    shelfService.changeFilters({ color: 'BLUE' });
    http.expectOne((candidate) => candidate.url === '/api/books').flush(page([], 0, 0));

    shelfService.chooseWishlist();

    const request = http.expectOne((candidate) => candidate.url === '/api/books');
    expect(request.request.params.toString()).toBe(
      'shelf=WISHLIST&search=&sort=TITLE&page=0&size=12',
    );
    request.flush(page(booksNamed('Ulisses'), 0, 1));
    expect(shelfService.wishlistChosen()).toBe(true);
    expect(shelfService.filters()).toEqual(NO_SHELF_FILTERS);
    expect(shelfService.titleKey()).toBe('books.shelf.WISHLIST');
  });

  it('stops showing the wishlist once all books are chosen', () => {
    shelfService.chooseWishlist();
    http.expectOne((candidate) => candidate.url === '/api/books').flush(page([], 0, 0));

    shelfService.showAllBooks();
    http.expectOne((candidate) => candidate.url === '/api/books').flush(page([], 0, 0));

    expect(shelfService.wishlistChosen()).toBe(false);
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

  function books(): TestRequest {
    return http.expectOne((candidate) => candidate.url === '/api/books');
  }

  function shownTitles(): (string | undefined)[] {
    return shelfService.books().map((book) => book.title);
  }

  function loadTwoPagesOfThree(): void {
    shelfService.showAllBooks();
    books().flush(page(booksNamed('A'), 0, 3));
    shelfService.loadMore();
    books().flush(page(booksNamed('B'), 1, 3));
  }

  it('keeps every loaded page when the books are refreshed', () => {
    loadTwoPagesOfThree();

    shelfService.refresh();
    answerShelves();
    const refreshed = books();
    expect(refreshed.request.params.get('page')).toBe('0');
    expect(refreshed.request.params.get('size')).toBe('24');
    refreshed.flush(page(booksNamed('A', 'B'), 0, 2));

    expect(shelfService.hasMore()).toBe(true);
    shelfService.loadMore();
    const next = books();
    expect(next.request.params.get('page')).toBe('2');
    expect(next.request.params.get('size')).toBe('12');
    next.flush(page(booksNamed('C'), 2, 3));
    expect(shownTitles()).toEqual(['A', 'B', 'C']);
    expect(shelfService.hasMore()).toBe(false);
  });

  it('has nothing more to load when the refresh brought every book', () => {
    loadTwoPagesOfThree();

    shelfService.refresh();
    answerShelves();
    books().flush(page(booksNamed('A', 'B'), 0, 1));

    expect(shelfService.hasMore()).toBe(false);
  });

  it('returns from a series to the same books, search, filters and scroll position', () => {
    shelfService.changeSearch('saga');
    books().flush(page([], 0, 0));
    shelfService.changeFilters({ binding: 'HARDCOVER' });
    books().flush(page(booksNamed('A'), 0, 3));
    shelfService.loadMore();
    books().flush(page(booksNamed('B'), 1, 3));
    shelfService.scrolledTo(1800);

    shelfService.changeFilters({ series: 's1' });
    books().flush(page(booksNamed('S'), 0, 1));
    shelfService.scrolledTo(300);
    const scrollRequests = shelfService.scrollRequests();
    shelfService.changeFilters({ series: null });

    expect(shownTitles()).toEqual(['A', 'B']);
    expect(shelfService.search()).toBe('saga');
    expect(shelfService.filters()).toEqual({ ...NO_SHELF_FILTERS, binding: 'HARDCOVER' });
    expect(shelfService.scrollTop()).toBe(1800);
    expect(shelfService.scrollRequests()).toBe(scrollRequests + 1);
    const refreshed = books();
    expect(refreshed.request.params.get('size')).toBe('24');
    refreshed.flush(page(booksNamed('A', 'B2'), 0, 2));
    expect(shownTitles()).toEqual(['A', 'B2']);
  });

  it('names the read and unread books instead of the shelf behind them', () => {
    expect(shelfService.titleKey()).toBe('books.shelf.ALL');
    shelfService.chooseReading('FINISHED');
    books().flush(page([], 0, 0));
    expect(shelfService.titleKey()).toBe('books.filter.readingShelf.FINISHED');

    shelfService.changeFilters({ reading: 'NOT_FINISHED' });
    books().flush(page([], 0, 0));
    expect(shelfService.titleKey()).toBe('books.filter.readingShelf.NOT_FINISHED');
  });

  it('goes back to all books when the reading of the read books is cleared or changed', () => {
    const leaving: (() => void)[] = [
      () => shelfService.clearFilters(),
      () => shelfService.changeFilters({ reading: null }),
      () => shelfService.changeFilters({ reading: 'FAVORITE' }),
      () => shelfService.changeFilters({ series: 's1' }),
    ];
    for (const leave of leaving) {
      shelfService.chooseReading('FINISHED');
      books().flush(page([], 0, 0));

      leave();

      const request = books();
      expect(request.request.params.get('shelf')).toBe('ALL');
      request.flush(page([], 0, 0));
    }
  });

  it('names the chosen reading or state of the books, the state first', () => {
    shelfService.changeFilters({ reading: 'FAVORITE' });
    books().flush(page([], 0, 0));
    expect(shelfService.titleKey()).toBe('books.filter.readingShelf.FAVORITE');

    shelfService.choose('WISHLIST');
    books().flush(page([], 0, 0));
    expect(shelfService.titleKey()).toBe('books.shelf.WISHLIST');

    shelfService.clearFilters();
    books().flush(page([], 0, 0));
    expect(shelfService.titleKey()).toBe('books.shelf.ALL');
  });

  it('treats the state of a book as a filter that can be cleared', () => {
    shelfService.choose('WISHLIST');
    books().flush(page(booksNamed('A'), 0, 1));
    expect(shelfService.copyStatus()).toBe('WISHLIST');
    expect(shelfService.filtered()).toBe(true);

    shelfService.clearFilters();

    expect(books().request.params.get('shelf')).toBe('ALL');
    expect(shelfService.copyStatus()).toBeNull();
    expect(shelfService.filtered()).toBe(false);
  });

  it('returns from a series to the wishlist it was opened from', () => {
    shelfService.choose('WISHLIST');
    books().flush(page(booksNamed('A'), 0, 1));
    shelfService.changeFilters({ series: 's1' });
    const series = books();
    expect(series.request.params.get('shelf')).toBe('ALL');
    series.flush(page(booksNamed('S'), 0, 1));

    shelfService.changeFilters({ series: null });

    expect(shelfService.copyStatus()).toBe('WISHLIST');
    books().flush(page(booksNamed('A'), 0, 1));
  });

  it('starts from the top when all, read or unread books are chosen', () => {
    for (const choose of [
      () => shelfService.showAllBooks(),
      () => shelfService.chooseReading('FINISHED'),
    ]) {
      loadTwoPagesOfThree();
      shelfService.scrolledTo(1800);
      const scrollRequests = shelfService.scrollRequests();

      void choose();

      expect(shelfService.scrollTop()).toBe(0);
      expect(shelfService.scrollRequests()).toBe(scrollRequests + 1);
      books().flush(page(booksNamed('A'), 0, 3));
    }
  });

  it('returns to the place from before the first of the series visited one after another', () => {
    loadTwoPagesOfThree();
    shelfService.scrolledTo(900);
    shelfService.changeFilters({ series: 's1' });
    books().flush(page(booksNamed('S'), 0, 1));
    shelfService.changeFilters({ series: 's2' });
    books().flush(page(booksNamed('T'), 0, 1));

    shelfService.showAllBooks();

    expect(shownTitles()).toEqual(['A', 'B']);
    expect(shelfService.scrollTop()).toBe(900);
    books().flush(page(booksNamed('A', 'B'), 0, 2));
  });

  it('shows all books from the start when the place before the series was filtered', () => {
    shelfService.changeFilters({ binding: 'HARDCOVER' });
    books().flush(page(booksNamed('A'), 0, 1));
    shelfService.changeFilters({ series: 's1' });
    books().flush(page(booksNamed('S'), 0, 1));

    shelfService.clearFilters();

    expect(shelfService.filters()).toEqual(NO_SHELF_FILTERS);
    const request = books();
    expect(request.request.params.has('binding')).toBe(false);
    request.flush(page(booksNamed('Z'), 0, 1));
    expect(shownTitles()).toEqual(['Z']);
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
