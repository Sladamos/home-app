import { DOCUMENT, Injectable, computed, inject, signal } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { BookApiService, BookBackupFile } from '../data/book-api.service';
import {
  BookBackupChangesResponse,
  BookBackupFormat,
  BookBackupLanguage,
  BookBackupRestoreResponse,
  ChangedBookResponse,
  RestoredBookResponse,
} from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { ShelfService } from '../shelf/shelf.service';
import { BookWalkBook, BookWalkService } from '../walk/book-walk.service';
import { ConfirmService, ToastService } from '@home-app/shell';

export type BackupWork = 'downloading' | 'checking' | 'restoring';

const FIND_ISBN = 'findIsbn';
const LOOK_UP = 'lookUp';
const LISTED_BOOKS = 8;

@Injectable({ providedIn: 'root' })
export class BookBackupService {
  private readonly bookApiService = inject(BookApiService);
  private readonly shelfService = inject(ShelfService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly translocoService = inject(TranslocoService);
  private readonly bookWalkService = inject(BookWalkService);
  private readonly document = inject(DOCUMENT);

  readonly work = signal<BackupWork | null>(null);
  readonly busy = computed(() => this.work() !== null);

  download(format: BookBackupFormat): void {
    this.work.set('downloading');
    const language = this.sheetLanguage();
    this.bookApiService.downloadBackup({ format, language }).subscribe({
      next: (backup) => this.save(backup),
      error: (error: unknown) => this.fail(error),
    });
  }

  restore(file: Blob): void {
    this.work.set('checking');
    this.bookApiService.backupChanges(file).subscribe({
      next: (changes) => this.askToRestore(file, changes),
      error: (error: unknown) => this.fail(error),
    });
  }

  private askToRestore(file: Blob, changes: BookBackupChangesResponse): void {
    this.work.set(null);
    this.confirmService.ask({
      titleKey: 'books.backup.confirm.title',
      textKey: 'books.backup.confirm.text',
      params: { changes: this.describe(changes) },
      cancelKey: 'app.cancel',
      confirmKey: 'books.backup.confirm.ok',
      danger: true,
      options: [
        { id: FIND_ISBN, labelKey: 'books.backup.confirm.findIsbn', checked: true },
        { id: LOOK_UP, labelKey: 'books.backup.confirm.lookUp', checked: false },
      ],
      onConfirm: (checkedOptions) => this.upload(file, checkedOptions),
    });
  }

  private describe(changes: BookBackupChangesResponse): string {
    const newBooks = this.translocoService.translate('books.backup.changes.new', {
      count: changes.newBooks ?? 0,
    });
    const sentences = [newBooks, this.describeChanged(changes.changedBooks ?? [])];
    if (changes.replacesCovers) {
      sentences.push(this.translocoService.translate('books.backup.changes.covers'));
    }
    return sentences.join('\n');
  }

  private describeChanged(books: readonly ChangedBookResponse[]): string {
    if (!books.length) {
      return this.translocoService.translate('books.backup.changes.none');
    }
    const listed = books.slice(0, LISTED_BOOKS).map((book) => this.describeBook(book));
    const unlisted = books.length - listed.length;
    if (unlisted) {
      listed.push(
        this.translocoService.translate('books.backup.changes.more', { count: unlisted }),
      );
    }
    return this.translocoService.translate('books.backup.changes.changed', {
      count: books.length,
      books: listed.map((book) => `• ${book}`).join('\n'),
    });
  }

  private describeBook(book: ChangedBookResponse): string {
    const parts = (book.parts ?? []).map((part) =>
      this.translocoService.translate(`books.backup.parts.${part}`),
    );
    return `${book.title} (${parts.join(', ')})`;
  }

  private sheetLanguage(): BookBackupLanguage {
    const activeLanguage = this.translocoService.getActiveLang();
    return activeLanguage === 'pl' ? 'PL' : 'EN';
  }

  private upload(file: Blob, checkedOptions: ReadonlySet<string>): void {
    this.work.set('restoring');
    this.bookApiService.restoreBackup(file).subscribe({
      next: (restored) => this.restored(restored, checkedOptions),
      error: (error: unknown) => this.fail(error),
    });
  }

  private restored(restored: BookBackupRestoreResponse, checkedOptions: ReadonlySet<string>): void {
    this.work.set(null);
    this.shelfService.refresh();
    this.toastService.show({
      messageKey: 'books.backup.restored',
      params: { count: restored.restoredBooks ?? 0 },
    });
    const booksToWalk: BookWalkBook[] = (restored.books ?? [])
      .filter((book) => this.walksThrough(book, checkedOptions))
      .map((book) => ({ id: book.id ?? '', title: book.title ?? '' }));
    this.bookWalkService.start({ kind: 'loaded' }, booksToWalk);
  }

  private walksThrough(book: RestoredBookResponse, checkedOptions: ReadonlySet<string>): boolean {
    return book.hasIsbn ? checkedOptions.has(LOOK_UP) : checkedOptions.has(FIND_ISBN);
  }

  private save(backup: BookBackupFile): void {
    const url = URL.createObjectURL(backup.content);
    const link = this.document.createElement('a');
    link.href = url;
    link.download = backup.name;
    link.click();
    URL.revokeObjectURL(url);
    this.work.set(null);
    this.toastService.show({ messageKey: 'books.backup.downloaded' });
  }

  private fail(error: unknown): void {
    this.work.set(null);
    this.toastService.show({ messageKey: messageKeyOf(error) });
  }
}
