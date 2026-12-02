import { Injectable, signal } from '@angular/core';
import { BookDraft } from './book-draft';

export type OpenBookDialog =
  | { readonly kind: 'book'; readonly bookId: string }
  | { readonly kind: 'new'; readonly prefill: BookDraft | null };

@Injectable({ providedIn: 'root' })
export class BookDialogService {
  private readonly opened = signal<OpenBookDialog | null>(null);

  readonly current = this.opened.asReadonly();

  openBook(bookId: string): void {
    this.opened.set({ kind: 'book', bookId });
  }

  openNewBook(prefill: BookDraft | null = null): void {
    this.opened.set({ kind: 'new', prefill });
  }

  close(): void {
    this.opened.set(null);
  }
}
