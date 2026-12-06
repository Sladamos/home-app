import { ChangeDetectionStrategy, Component, OnInit, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { ClockService } from '../../core/clock.service';
import { ConfirmService } from '../../core/confirm/confirm.service';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { ToastService } from '../../core/toast/toast.service';
import { AppIcon } from '../../shared/app-icon';
import { BookApiService } from '../data/book-api.service';
import { TrashedBook } from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { BookCover } from '../shared/book-cover';
import { authorsText, firstAuthorText } from '../shared/book-labels';
import { ShelfService } from '../shelf/shelf.service';

const DAY_MS = 86_400_000;

@Component({
  selector: 'app-trash-page',
  imports: [AppIcon, BookCover, RouterLink, TranslocoDirective],
  templateUrl: './trash-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TrashPage implements OnInit {
  protected readonly authorsText = authorsText;
  protected readonly firstAuthorText = firstAuthorText;

  protected readonly localFormatService = inject(LocalFormatService);
  private readonly bookApiService = inject(BookApiService);
  private readonly shelfService = inject(ShelfService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly clockService = inject(ClockService);

  protected readonly books = signal<TrashedBook[]>([]);
  protected readonly loading = signal(true);
  protected readonly problem = signal<string | null>(null);
  protected readonly emptying = signal(false);
  protected readonly restoring = signal<string | null>(null);

  ngOnInit(): void {
    this.reload();
  }

  protected photoUrlOf(book: TrashedBook): string | null {
    const coverId = book.cover?.coverId;
    return coverId ? this.bookApiService.coverThumbnailUrl(coverId) : null;
  }

    protected daysInTrash(book: TrashedBook): number {
    const trashedAt = Date.parse(book.trash?.trashedAt ?? '');
    return Math.max(0, Math.floor((this.clockService.now().getTime() - trashedAt) / DAY_MS));
  }

  protected daysLeft(book: TrashedBook): number {
    const purgeDueAt = Date.parse(book.trash?.purgeDueAt ?? '');
    return Math.max(0, Math.ceil((purgeDueAt - this.clockService.now().getTime()) / DAY_MS));
  }

  protected restore(book: TrashedBook): void {
    this.restoring.set(book.id ?? null);
    this.bookApiService.restoreFromTrash(book.id ?? '').subscribe({
      next: () => {
        this.toastService.show({
          messageKey: 'books.toast.restored',
          params: { title: book.title ?? '' },
        });
        this.afterChange();
      },
      error: (error: unknown) => {
        this.restoring.set(null);
        this.problem.set(messageKeyOf(error));
      },
    });
  }

  protected askToEmpty(): void {
    const count = this.books().length;
    this.confirmService.ask({
      titleKey: 'books.trash.empty.title',
      textKey: this.localFormatService.pluralKey('books.trash.empty.text', count),
      params: { count },
      cancelKey: 'app.cancel',
      confirmKey: 'books.trash.empty.ok',
      danger: true,
      onConfirm: () => this.empty(count),
    });
  }

  private empty(count: number): void {
    this.emptying.set(true);
    this.bookApiService.emptyTrash().subscribe({
      next: () => {
        this.toastService.show({
          messageKey: this.localFormatService.pluralKey('books.toast.purged', count),
          params: { count },
        });
        this.afterChange();
      },
      error: (error: unknown) => {
        this.emptying.set(false);
        this.problem.set(messageKeyOf(error));
      },
    });
  }

  private afterChange(): void {
    this.shelfService.refresh();
    this.reload();
  }

  private reload(): void {
    this.bookApiService.trash().subscribe({
      next: (books) => {
        this.books.set(books);
        this.loading.set(false);
        this.emptying.set(false);
        this.restoring.set(null);
        this.problem.set(null);
      },
      error: (error: unknown) => {
        this.loading.set(false);
        this.emptying.set(false);
        this.restoring.set(null);
        this.problem.set(messageKeyOf(error));
      },
    });
  }
}
