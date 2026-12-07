import { Injectable, computed, inject, signal } from '@angular/core';
import { Subscription } from 'rxjs';
import { BookApiService } from '../data/book-api.service';
import {
  BookShelf,
  BookShelfFilters,
  BookShelfPage,
  BookShelfSort,
  BookShelvesView,
  BookSummary,
  NO_SHELF_FILTERS,
  ReadingShelf,
  ShelfEntry,
} from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { ShelfFilterOptionsService } from './shelf-filter-options.service';
import { BookSeriesService } from '../series/book-series.service';
import { ConfirmService } from '@home-app/shell';

@Injectable({ providedIn: 'root' })
export class ShelfService {
  private readonly bookApiService = inject(BookApiService);
  private readonly bookSeriesService = inject(BookSeriesService);
  private readonly shelfFilterOptionsService = inject(ShelfFilterOptionsService);
  private readonly confirmService = inject(ConfirmService);
  private readonly unsavedSeries = signal<string | null>(null);
  private readonly discardedSeries = signal(0);
  readonly hasUnsavedSeries = computed(() => this.unsavedSeries() !== null);
  private pageRequest: Subscription | null = null;

  readonly seriesDiscards = this.discardedSeries.asReadonly();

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

  readonly hasMore = computed(() => this.loadedPage() + 1 < this.totalPages());
  readonly filtered = computed(() => {
    const { reading, color, binding, language, series } = this.filters();
    return !!(reading || color || binding || language || series);
  });
  readonly allBooks = computed(() => this.countOf('ALL'));
  readonly inSeries = computed(() => this.filters().series !== null);
  readonly booksToCount = computed(() => {
    const series = this.bookSeriesService.byId(this.filters().series);
    return series ? series.books : this.allBooks();
  });
  readonly trashedBooks = computed(() => this.overview()?.trashedBooks ?? 0);
  readonly currentlyReading = computed(() => this.overview()?.currentlyReading ?? []);
  readonly booksWithoutIsbn = computed(() => this.overview()?.booksWithoutIsbn ?? []);

  readingCountOf(reading: ReadingShelf): number {
    const counts = this.overview()?.readingCounts ?? [];
    return counts.find((count) => count.reading === reading)?.books ?? 0;
  }

  readingChosen(reading: ReadingShelf): boolean {
    return this.shelf() === 'EXCEPT_WISHLIST' && this.filters().reading === reading;
  }

  chooseReading(reading: ReadingShelf): Promise<boolean> {
    return this.afterLeavingSeries(() => {
      this.shelf.set('EXCEPT_WISHLIST');
      this.filters.set({ ...NO_SHELF_FILTERS, reading });
      this.reloadBooks();
    });
  }

  countOf(shelf: BookShelf): number {
    const counts = this.overview()?.shelves ?? [];
    return counts.find((count) => count.shelf === shelf)?.books ?? 0;
  }

  showAllBooks(): Promise<boolean> {
    return this.afterLeavingSeries(() => {
      this.shelf.set('ALL');
      this.filters.set(NO_SHELF_FILTERS);
      this.reloadBooks();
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
      this.filters.update((filters) => this.filtersAfter(filters, change));
      this.reloadBooks();
    });
  }

  clearFilters(): Promise<boolean> {
    return this.afterLeavingSeries(() => {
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

  private filtersAfter(
    filters: BookShelfFilters,
    change: Partial<BookShelfFilters>,
  ): BookShelfFilters {
    if (!change.series) {
      return { ...filters, ...change };
    }
    this.search.set('');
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
    this.reloadBooks();
  }

  loadMore(): void {
    if (this.loading() || this.loadingMore() || !this.hasMore()) {
      return;
    }
    this.loadingMore.set(true);
    this.requestPage(this.loadedPage() + 1);
  }

  private reloadOverview(): void {
    this.bookApiService.shelves().subscribe({
      next: (overview) => this.overview.set(overview),
      error: (error: unknown) => this.problem.set(messageKeyOf(error)),
    });
  }

  private reloadBooks(): void {
    this.loading.set(true);
    this.loadingMore.set(false);
    this.requestPage(0);
  }

  private requestPage(page: number): void {
    this.pageRequest?.unsubscribe();
    const query = {
      shelf: this.shelf(),
      search: this.search(),
      sort: this.sort(),
      filters: this.filters(),
      page,
    };
    this.pageRequest = this.bookApiService.shelfPage(query).subscribe({
      next: (shelfPage) => this.accept(shelfPage, query.filters.series),
      error: (error: unknown) => this.fail(error),
    });
  }

  private accept(shelfPage: BookShelfPage, series: string | null): void {
    const page = shelfPage.page ?? 0;
    this.loadedSeries.set(series);
    const entries = shelfPage.entries ?? [];
    this.entries.update((loaded) => (page === 0 ? entries : [...loaded, ...entries]));
    this.loadedPage.set(page);
    this.totalPages.set(shelfPage.totalPages ?? 0);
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
