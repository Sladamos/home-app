import { Injectable, signal } from '@angular/core';

export type OpenBookDialog =
  { readonly kind: 'book'; readonly bookId: string } | { readonly kind: 'new' };

@Injectable({ providedIn: 'root' })
export class BookDialogService {
  private readonly opened = signal<OpenBookDialog | null>(null);

  readonly current = this.opened.asReadonly();

  openBook(bookId: string): void {
    this.opened.set({ kind: 'book', bookId });
  }

  openNewBook(): void {
    this.opened.set({ kind: 'new' });
  }

  close(): void {
    this.opened.set(null);
  }
}
