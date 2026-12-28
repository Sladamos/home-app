import { Injectable, computed, inject, signal } from '@angular/core';
import { Subscription } from 'rxjs';
import {
  BookApiService,
  MOST_SHELF_PAGES_AT_ONCE,
  SHELF_PAGE_SIZE,
  WHOLE_SERIES_SIZE,
} from '../data/book-api.service';
import {
  BookShelf,
  BookShelfFilters,
  BookShelfPage,
  BookShelfSort,
  BookShelvesView,
  BookSummary,
  COPY_STATUSES,
  NO_SHELF_FILTERS,
  ReadingShelf,
  ShelfEntry,
} from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { ShelfFilterOptionsService } from './shelf-filter-options.service';
import { BookSeriesService } from '../series/book-series.service';
import { ConfirmService } from '@home-app/shell';

interface LoadedPages {
  readonly series: string | null;
  readonly pagesAtOnce: number;
}

interface ShelfPlace {
  readonly shelf: BookShelf;
  readonly search: string;
  readonly filters: BookShelfFilters;
  readonly entries: ShelfEntry[];
  readonly loadedPage: number;
  readonly totalPages: number;
  readonly totalBooks: number;
  readonly scrollTop: number;
}

@Injectable({ providedIn: 'root' })
export class ShelfService {
  private readonly bookApiService = inject(BookApiService);
  private readonly bookSeriesService = inject(BookSeriesService);
  private readonly shelfFilterOptionsService = inject(ShelfFilterOptionsService);
  private readonly confirmService = inject(ConfirmService);
  private readonly unsavedSeries = signal<string | null>(null);
  private readonly discardedSeries = signal(0);
  readonly hasUnsavedSeries = computed(() => this.unsavedSeries() !== null);
  private readonly requestedScrolls = signal(0);
  private pageRequest: Subscription | null = null;
  private placeBeforeSeries: ShelfPlace | null = null;
  private lastScrollTop = 0;

  readonly seriesDiscards = this.discardedSeries.asReadonly();

  readonly scrollRequests = this.requestedScrolls.asReadonly();

  readonly shelf = signal<BookShelf>('ALL');
  readonly search = signal('');
  readonly sort = signal<BookShelfSort>('TITLE');
  readonly filters = signal<BookShelfFilters>(NO_SHELF_FILTERS);
  readonly entries = signal<ShelfEntry[]>([]);
  readonly loadedSeries = signal<string | null>(null);
  readonly books = computed<BookSummary[]>(() =>
    this.entries().flatMap((entry) =>
      entry.book ? [entry.book] : (entry.series?.firstBooks ?? []),
    ),
  );
  readonly shownBooks = computed(() =>
    this.entries().reduce((shown, entry) => shown + (entry.series?.books ?? 1), 0),
  );
  readonly totalBooks = signal(0);
  readonly loading = signal(true);
  readonly loadingMore = signal(false);
  readonly problem = signal<string | null>(null);
  readonly overview = signal<BookShelvesView | null>(null);

  private readonly loadedPage = signal(-1);
  private readonly totalPages = signal(0);

  readonly copyStatus = computed(
    () => COPY_STATUSES.find((status) => status === this.shelf()) ?? null,
  );
  readonly inReading = computed(() => this.shelf() === 'EXCEPT_WISHLIST');
  readonly wishlistChosen = computed(() => this.shelf() === 'WISHLIST');
  readonly titleKey = computed(() => {
    const reading = this.filters().reading;
    return reading && !this.copyStatus()
      ? `books.filter.readingShelf.${reading}`
      : `books.shelf.${this.shelf()}`;
  });
  readonly hasMore = computed(() => this.loadedPage() + 1 < this.totalPages());
  readonly filtered = computed(() => {
    const { reading, color, binding, language, series } = this.filters();
    return !!(this.copyStatus() || reading || color || binding || language || series);
  });
  readonly allBooks = computed(() => this.countOf('ALL'));
  readonly inSeries = computed(() => this.filters().series !== null);
  readonly booksToCount = computed(() => {
    const series = this.bookSeriesService.byId(this.filters().series);
    return series ? series.books : this.allBooks();
  });
  readonly trashedBooks = computed(() => this.overview()?.trashedBooks ?? 0);
  readonly currentlyReading = computed(() => this.overview()?.currentlyReading ?? []);
  readonly incompleteBooks = computed(() => this.overview()?.incompleteBooks ?? []);

  readingCountOf(reading: ReadingShelf): number {
    const counts = this.overview()?.readingCounts ?? [];
    return counts.find((count) => count.reading === reading)?.books ?? 0;
  }

  readingChosen(reading: ReadingShelf): boolean {
    return this.inReading() && this.filters().reading === reading;
  }

  chooseReading(reading: ReadingShelf): Promise<boolean> {
    return this.afterLeavingSeries(() => {
      this.shelf.set('EXCEPT_WISHLIST');
      this.filters.set({ ...NO_SHELF_FILTERS, reading });
      this.startFromTop();
    });
  }

  chooseWishlist(): Promise<boolean> {
    return this.afterLeavingSeries(() => {
      this.shelf.set('WISHLIST');
      this.filters.set(NO_SHELF_FILTERS);
      this.startFromTop();
    });
  }

  scrolledTo(scrollTop: number): void {
    this.lastScrollTop = scrollTop;
  }

  scrollTop(): number {
    return this.lastScrollTop;
  }

  countOf(shelf: BookShelf): number {
    const counts = this.overview()?.shelves ?? [];
    return counts.find((count) => count.shelf === shelf)?.books ?? 0;
  }

  showAllBooks(): Promise<boolean> {
    return this.afterLeavingSeries(() => {
      if (this.returnToUnfilteredPlace()) {
        return;
      }
      this.shelf.set('ALL');
      this.filters.set(NO_SHELF_FILTERS);
      this.startFromTop();
    });
  }

  choose(shelf: BookShelf): Promise<boolean> {
    return this.afterLeavingSeries(() => {
      this.shelf.set(shelf);
      this.reloadBooks();
    });
  }

  changeSearch(search: string): Promise<boolean> {
    return this.afterLeavingSeries(() => {
      this.search.set(search);
      this.reloadBooks();
    });
  }

  changeSort(sort: BookShelfSort): Promise<boolean> {
    return this.afterLeavingSeries(() => {
      this.sort.set(sort);
      this.reloadBooks();
    });
  }

  showInOrder(books: readonly BookSummary[]): void {
    this.entries.set(books.map((book) => ({ book })));
  }

  changeFilters(change: Partial<BookShelfFilters>): Promise<boolean> {
    return this.afterLeavingSeries(() => {
      if (change.series === null && this.returnToPlace()) {
        return;
      }
      if (change.series && !this.inSeries()) {
        this.rememberPlace();
      }
      this.filters.update((filters) => this.filtersAfter(filters, change));
      if (this.inReading() && !this.hasReadingPage()) {
        this.shelf.set('ALL');
      }
      this.reloadBooks();
    });
  }

  clearFilters(): Promise<boolean> {
    return this.afterLeavingSeries(() => {
      if (this.returnToUnfilteredPlace()) {
        return;
      }
      this.shelf.set('ALL');
      this.filters.set(NO_SHELF_FILTERS);
      this.reloadBooks();
    });
  }

  markUnsavedSeries(name: string | null): void {
    this.unsavedSeries.set(name);
  }

  leaveSeries(): Promise<boolean> {
    const name = this.unsavedSeries();
    if (name === null) {
      return Promise.resolve(true);
    }
    return new Promise((resolve) =>
      this.confirmService.ask({
        titleKey: 'books.discard.title',
        textKey: 'books.series.discard.text',
        params: { title: name },
        cancelKey: 'books.series.discard.back',
        confirmKey: 'books.discard.ok',
        danger: true,
        onConfirm: () => {
          this.discardSeriesChanges();
          resolve(true);
        },
        onCancel: () => resolve(false),
      }),
    );
  }

  private rememberPlace(): void {
    this.placeBeforeSeries = {
      shelf: this.shelf(),
      search: this.search(),
      filters: this.filters(),
      entries: this.entries(),
      loadedPage: this.loadedPage(),
      totalPages: this.totalPages(),
      totalBooks: this.totalBooks(),
      scrollTop: this.lastScrollTop,
    };
  }

  private returnToUnfilteredPlace(): boolean {
    const place = this.placeBeforeSeries;
    const unfiltered =
      place?.shelf === 'ALL' && Object.values(place.filters).every((filter) => filter === null);
    return unfiltered && this.returnToPlace();
  }

  private returnToPlace(): boolean {
    const place = this.placeBeforeSeries;
    if (!place || !this.inSeries()) {
      return false;
    }
    this.placeBeforeSeries = null;
    this.shelf.set(place.shelf);
    this.search.set(place.search);
    this.filters.set(place.filters);
    this.entries.set(place.entries);
    this.loadedSeries.set(null);
    this.loadedPage.set(place.loadedPage);
    this.totalPages.set(place.totalPages);
    this.totalBooks.set(place.totalBooks);
    this.scrollTo(place.scrollTop);
    this.reloadLoadedBooks();
    return true;
  }

  private hasReadingPage(): boolean {
    const reading = this.filters().reading;
    return reading === 'FINISHED' || reading === 'NOT_FINISHED';
  }

  private filtersAfter(
    filters: BookShelfFilters,
    change: Partial<BookShelfFilters>,
  ): BookShelfFilters {
    if (!change.series) {
      return { ...filters, ...change };
    }
    this.search.set('');
    this.shelf.set('ALL');
    return { ...NO_SHELF_FILTERS, series: change.series };
  }

  private afterLeavingSeries(then: () => void): Promise<boolean> {
    if (this.unsavedSeries() === null) {
      then();
      return Promise.resolve(true);
    }
    return this.leaveSeries().then((left) => {
      if (left) {
        then();
      }
      return left;
    });
  }

  private discardSeriesChanges(): void {
    this.unsavedSeries.set(null);
    this.discardedSeries.update((discards) => discards + 1);
  }

  refresh(): void {
    this.bookSeriesService.load();
    this.shelfFilterOptionsService.load();
    this.reloadOverview();
    this.reloadLoadedBooks();
  }

  loadMore(): void {
    if (this.loading() || this.loadingMore() || !this.hasMore()) {
      return;
    }
    this.loadingMore.set(true);
    this.requestPage(this.loadedPage() + 1, 1);
  }

  private reloadOverview(): void {
    this.bookApiService.shelves().subscribe({
      next: (overview) => this.overview.set(overview),
      error: (error: unknown) => this.problem.set(messageKeyOf(error)),
    });
  }

  private startFromTop(): void {
    this.scrollTo(0);
    this.reloadBooks();
  }

  private scrollTo(scrollTop: number): void {
    this.lastScrollTop = scrollTop;
    this.requestedScrolls.update((requests) => requests + 1);
  }

  private reloadBooks(): void {
    this.reloadPages(1);
  }

  private reloadLoadedBooks(): void {
    const loadedPages = Math.max(1, this.loadedPage() + 1);
    this.reloadPages(Math.min(loadedPages, MOST_SHELF_PAGES_AT_ONCE));
  }

  private reloadPages(pages: number): void {
    this.loading.set(true);
    this.loadingMore.set(false);
    this.requestPage(0, pages);
  }

  private requestPage(page: number, pagesAtOnce: number): void {
    this.pageRequest?.unsubscribe();
    const query = {
      shelf: this.shelf(),
      search: this.search(),
      sort: this.sort(),
      filters: this.filters(),
      page,
      size: this.inSeries() ? WHOLE_SERIES_SIZE : SHELF_PAGE_SIZE * pagesAtOnce,
    };
    this.pageRequest = this.bookApiService.shelfPage(query).subscribe({
      next: (shelfPage) => this.accept(shelfPage, { series: query.filters.series, pagesAtOnce }),
      error: (error: unknown) => this.fail(error),
    });
  }

  private accept(shelfPage: BookShelfPage, { series, pagesAtOnce }: LoadedPages): void {
    const page = shelfPage.page ?? 0;
    this.loadedSeries.set(series);
    const entries = shelfPage.entries ?? [];
    this.entries.update((loaded) => (page === 0 ? entries : [...loaded, ...entries]));
    const answeredPages = shelfPage.totalPages ?? 0;
    this.loadedPage.set(page + pagesAtOnce - 1);
    this.totalPages.set(answeredPages > 1 ? answeredPages + pagesAtOnce - 1 : answeredPages);
    this.totalBooks.set(shelfPage.totalBooks ?? 0);
    this.problem.set(null);
    this.loading.set(false);
    this.loadingMore.set(false);
  }

  private fail(error: unknown): void {
    this.problem.set(messageKeyOf(error));
    this.loading.set(false);
    this.loadingMore.set(false);
  }
}
