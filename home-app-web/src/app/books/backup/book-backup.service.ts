import { DOCUMENT, Injectable, inject, signal } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { ConfirmService } from '../../core/confirm/confirm.service';
import { ToastService } from '../../core/toast/toast.service';
import { BookApiService, BookBackupFile } from '../data/book-api.service';
import { messageKeyOf } from '../data/problem-message';
import { BookBackupFormat, BookBackupLanguage } from '../data/book-models';
import { ShelfService } from '../shelf/shelf.service';

@Injectable({ providedIn: 'root' })
export class BookBackupService {
  private readonly bookApiService = inject(BookApiService);
  private readonly shelfService = inject(ShelfService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly translocoService = inject(TranslocoService);
  private readonly document = inject(DOCUMENT);

  readonly busy = signal(false);

  download(format: BookBackupFormat): void {
    this.busy.set(true);
    const language = this.sheetLanguage();
    this.bookApiService.downloadBackup({ format, language }).subscribe({
      next: (backup) => this.save(backup),
      error: (error: unknown) => this.fail(error),
    });
  }

  restore(file: Blob): void {
    this.confirmService.ask({
      titleKey: 'books.backup.confirm.title',
      textKey: 'books.backup.confirm.text',
      cancelKey: 'app.cancel',
      confirmKey: 'books.backup.confirm.ok',
      danger: true,
      onConfirm: () => this.upload(file),
    });
  }

  private sheetLanguage(): BookBackupLanguage {
    const activeLanguage = this.translocoService.getActiveLang();
    return activeLanguage === 'pl' ? 'PL' : 'EN';
  }

  private upload(file: Blob): void {
    this.busy.set(true);
    this.bookApiService.restoreBackup(file).subscribe({
      next: (restoredBooks) => {
        this.busy.set(false);
        this.shelfService.refresh();
        this.toastService.show({
          messageKey: 'books.backup.restored',
          params: { count: restoredBooks },
        });
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  private save(backup: BookBackupFile): void {
    const url = URL.createObjectURL(backup.content);
    const link = this.document.createElement('a');
    link.href = url;
    link.download = backup.name;
    link.click();
    URL.revokeObjectURL(url);
    this.busy.set(false);
    this.toastService.show({ messageKey: 'books.backup.downloaded' });
  }

  private fail(error: unknown): void {
    this.busy.set(false);
    this.toastService.show({ messageKey: messageKeyOf(error) });
  }
}
