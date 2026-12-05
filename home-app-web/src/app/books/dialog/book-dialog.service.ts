import { Injectable, signal } from '@angular/core';
import { Subject } from 'rxjs';
import { BookDraft } from './book-draft';

export type OpenBookDialog =
  | { readonly kind: 'book'; readonly bookId: string }
  | { readonly kind: 'new'; readonly prefill: BookDraft | null; readonly lookUpAtStart: boolean };

export interface BookDialogClosing {
  readonly added: boolean;
}

@Injectable({ providedIn: 'root' })
export class BookDialogService {
  private readonly opened = signal<OpenBookDialog | null>(null);
  private readonly closingEvents = new Subject<BookDialogClosing>();

  readonly current = this.opened.asReadonly();
  readonly closings = this.closingEvents.asObservable();

  openBook(bookId: string): void {
    this.opened.set({ kind: 'book', bookId });
  }

  openNewBook(prefill: BookDraft | null = null, lookUpAtStart = false): void {
    this.opened.set({ kind: 'new', prefill, lookUpAtStart });
  }

  close(): void {
    this.closeWith({ added: false });
  }

  closeAfterAdding(): void {
    this.closeWith({ added: true });
  }

  private closeWith(closing: BookDialogClosing): void {
    if (this.opened() === null) {
      return;
    }
    this.opened.set(null);
    this.closingEvents.next(closing);
  }
}
