import { Injectable, computed, effect, inject, signal, untracked } from '@angular/core';
import { EMPTY, catchError, switchMap } from 'rxjs';
import { ToastService } from '../../core/toast/toast.service';
import { BookApiService } from '../data/book-api.service';
import { BookDialogService } from '../dialog/book-dialog.service';

export interface SeriesWalkBook {
  readonly id: string;
  readonly title: string;
}

interface SeriesWalk {
  readonly seriesName: string;
  readonly books: SeriesWalkBook[];
  readonly position: number;
}

export interface SeriesWalkStep {
  readonly seriesName: string;
  readonly book: SeriesWalkBook;
  readonly number: number;
  readonly count: number;
  readonly last: boolean;
}

@Injectable({ providedIn: 'root' })
export class SeriesWalkService {
  private readonly bookDialogService = inject(BookDialogService);
  private readonly bookApiService = inject(BookApiService);
  private readonly toastService = inject(ToastService);
  private readonly walk = signal<SeriesWalk | null>(null);

  readonly step = computed<SeriesWalkStep | null>(() => {
    const walk = this.walk();
    const book = walk?.books[walk.position];
    if (!walk || !book) {
      return null;
    }
    return {
      seriesName: walk.seriesName,
      book,
      number: walk.position + 1,
      count: walk.books.length,
      last: walk.position === walk.books.length - 1,
    };
  });

  constructor() {
    effect(() => {
      const opened = this.bookDialogService.current();
      if (opened?.kind !== 'book') {
        untracked(() => this.walk.set(null));
      }
    });
  }

  start(seriesName: string, books: SeriesWalkBook[]): void {
    if (books.length === 0) {
      return;
    }
    this.walk.set({ seriesName, books, position: 0 });
    this.openCurrent();
  }

  isWalking(bookId: string): boolean {
    return this.step()?.book.id === bookId;
  }

  next(): void {
    const walk = this.walk();
    if (!walk) {
      return;
    }
    if (walk.position + 1 >= walk.books.length) {
      this.finish(walk);
      return;
    }
    this.walk.set({ ...walk, position: walk.position + 1 });
    this.openCurrent();
  }

  stop(): void {
    this.walk.set(null);
  }

  private openCurrent(): void {
    const walk = this.walk();
    const book = walk?.books[walk.position];
    if (!walk || !book) {
      return;
    }
    this.bookDialogService.openBook(book.id);
    const following = walk.books[walk.position + 1];
    if (following) {
      this.prepareLookupOf(following);
    }
  }

  private prepareLookupOf(book: SeriesWalkBook): void {
    this.bookApiService
      .book(book.id)
      .pipe(
        switchMap((view) => {
          const isbn = view.details?.edition?.isbn?.trim();
          return isbn ? this.bookApiService.lookUpIsbn(isbn) : EMPTY;
        }),
        catchError(() => EMPTY),
      )
      .subscribe();
  }

  private finish(walk: SeriesWalk): void {
    this.walk.set(null);
    this.bookDialogService.close();
    this.toastService.show({
      messageKey: 'books.walk.done',
      params: { series: walk.seriesName },
    });
  }
}
