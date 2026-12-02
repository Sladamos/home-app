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
  ShelfEntry,
} from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { BookSeriesService } from '../series/book-series.service';

@Injectable({ providedIn: 'root' })
export class ShelfService {
  private readonly bookApiService = inject(BookApiService);
  private readonly bookSeriesService = inject(BookSeriesService);
  private pageRequest: Subscription | null = null;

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
    const { color, binding, language, series } = this.filters();
    return !!(color || binding || language || series);
  });
  readonly allBooks = computed(() => this.countOf('ALL'));
  readonly trashedBooks = computed(() => this.overview()?.trashedBooks ?? 0);
  readonly currentlyReading = computed(() => this.overview()?.currentlyReading ?? []);

  countOf(shelf: BookShelf): number {
    const counts = this.overview()?.shelves ?? [];
    return counts.find((count) => count.shelf === shelf)?.books ?? 0;
  }

  choose(shelf: BookShelf): void {
    this.shelf.set(shelf);
    this.reloadBooks();
  }

  changeSearch(search: string): void {
    this.search.set(search);
    this.reloadBooks();
  }

  changeSort(sort: BookShelfSort): void {
    this.sort.set(sort);
    this.reloadBooks();
  }

  showInOrder(books: readonly BookSummary[]): void {
    this.entries.set(books.map((book) => ({ book })));
  }

  changeFilters(change: Partial<BookShelfFilters>): void {
    this.filters.update((filters) => ({ ...filters, ...change }));
    this.reloadBooks();
  }

  clearFilters(): void {
    this.filters.set(NO_SHELF_FILTERS);
    this.reloadBooks();
  }

  showEverything(): void {
    this.shelf.set('ALL');
    this.search.set('');
    this.filters.set(NO_SHELF_FILTERS);
    this.reloadBooks();
  }

  refresh(): void {
    this.bookSeriesService.load();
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
