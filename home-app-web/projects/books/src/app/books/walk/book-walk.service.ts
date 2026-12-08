import { Injectable, computed, effect, inject, signal, untracked } from '@angular/core';
import { EMPTY, catchError, switchMap } from 'rxjs';
import { BookApiService } from '../data/book-api.service';
import { MissingData } from '../data/book-models';
import { BookDialogService } from '../dialog/book-dialog.service';
import { ToastService } from '@home-app/shell';

export type BookWalkPurpose =
  | { readonly kind: 'series'; readonly seriesName: string }
  | { readonly kind: 'loaded' }
  | { readonly kind: 'missingData' };

export interface BookWalkBook {
  readonly id: string;
  readonly title: string;
  readonly missing?: readonly MissingData[];
}

interface BookWalk {
  readonly purpose: BookWalkPurpose;
  readonly books: readonly BookWalkBook[];
  readonly position: number;
}

export interface BookWalkStep {
  readonly purpose: BookWalkPurpose;
  readonly book: BookWalkBook;
  readonly number: number;
  readonly count: number;
  readonly last: boolean;
}

@Injectable({ providedIn: 'root' })
export class BookWalkService {
  private readonly bookDialogService = inject(BookDialogService);
  private readonly bookApiService = inject(BookApiService);
  private readonly toastService = inject(ToastService);
  private readonly walk = signal<BookWalk | null>(null);

  readonly step = computed<BookWalkStep | null>(() => {
    const walk = this.walk();
    const book = walk?.books[walk.position];
    if (!walk || !book) {
      return null;
    }
    return {
      purpose: walk.purpose,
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

  start(purpose: BookWalkPurpose, books: readonly BookWalkBook[]): void {
    if (books.length === 0) {
      return;
    }
    this.walk.set({ purpose, books, position: 0 });
    this.openCurrent();
  }

  isWalking(bookId: string): boolean {
    return this.step()?.book.id === bookId;
  }

  looksUpAtStart(bookId: string): boolean {
    return this.isWalking(bookId) && this.step()?.purpose.kind !== 'missingData';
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
    if (following && walk.purpose.kind !== 'missingData') {
      this.prepareLookupOf(following);
    }
  }

  private prepareLookupOf(book: BookWalkBook): void {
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

  private finish(walk: BookWalk): void {
    this.walk.set(null);
    this.bookDialogService.close();
    if (walk.purpose.kind === 'series') {
      this.toastService.show({
        messageKey: 'books.walk.done',
        params: { series: walk.purpose.seriesName },
      });
      return;
    }
    this.toastService.show({
      messageKey: `books.walk.${walk.purpose.kind}Done`,
      params: { count: walk.books.length },
    });
  }
}
