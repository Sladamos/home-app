import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, concat, of } from 'rxjs';
import { last, map, switchMap } from 'rxjs/operators';
import { TranslocoService } from '@jsverse/transloco';
import { ConfirmService } from '../../core/confirm/confirm.service';
import { ToastService } from '../../core/toast/toast.service';
import { BookApiService } from '../data/book-api.service';
import { BookView, DEFAULT_COVER_COLOR } from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { BookSeriesService } from '../series/book-series.service';
import { SeriesWalkService } from '../series/series-walk.service';
import { ShelfService } from '../shelf/shelf.service';
import { BookDialogService } from './book-dialog.service';
import {
  BookDraft,
  CopyDraft,
  DraftPart,
  ReadingDraft,
  changedParts,
  copyProblem,
  draftErrors,
  draftOf,
  emptyDraft,
  nextPartDraft,
  nextVolumeDraft,
  patchRequestOf,
} from './book-draft';

export type BookEditorView = 'details' | 'form';

@Injectable()
export class BookEditorService {
  private readonly bookApiService = inject(BookApiService);
  private readonly shelfService = inject(ShelfService);
  private readonly bookDialogService = inject(BookDialogService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  private readonly translocoService = inject(TranslocoService);
  private readonly bookSeriesService = inject(BookSeriesService);
  private readonly seriesWalkService = inject(SeriesWalkService);
  private bookId = '';

  readonly view = signal<BookEditorView>('details');
  readonly loaded = signal(false);
  readonly loadProblem = signal<string | null>(null);
  readonly saved = signal<BookDraft>(emptyDraft(DEFAULT_COVER_COLOR));
  readonly draft = signal<BookDraft>(emptyDraft(DEFAULT_COVER_COLOR));
  readonly saving = signal(false);
  readonly duplicating = signal(false);
  readonly lookUpAtStart = signal(false);
  readonly saveProblem = signal<string | null>(null);
  readonly showFieldErrors = signal(false);
  readonly copyEditing = signal(false);
  readonly showCopyProblem = signal(false);

  readonly changed = computed<DraftPart[]>(() => changedParts(this.draft(), this.saved()));
  readonly dirty = computed(() => this.changed().length > 0);
  readonly fieldErrors = computed(() => draftErrors(this.draft()));
  readonly invalidFields = computed(() =>
    this.showFieldErrors() ? Object.keys(this.fieldErrors()) : [],
  );
  readonly copyProblem = computed(() =>
    this.showCopyProblem() ? copyProblem(this.draft().copy) : null,
  );

  open(bookId: string): void {
    this.bookId = bookId;
    this.loaded.set(false);
    this.loadProblem.set(null);
    this.view.set('details');
    this.bookApiService.book(bookId).subscribe({
      next: (book) => this.acceptOpened(bookId, book),
      error: (error: unknown) => this.loadProblem.set(messageKeyOf(error)),
    });
  }

  saveAndGoOn(): void {
    if (this.dirty()) {
      this.save();
      return;
    }
    this.seriesWalkService.next();
  }

  skip(): void {
    this.leave(() => this.seriesWalkService.next());
  }

  changeDraft(draft: BookDraft): void {
    this.draft.set(draft);
    this.saveProblem.set(null);
  }

  changeCopy(copy: CopyDraft): void {
    this.changeDraft({ ...this.draft(), copy });
    this.showCopyProblem.set(false);
  }

  changeReading(reading: ReadingDraft): void {
    this.changeDraft({ ...this.draft(), reading });
  }

  showForm(): void {
    this.view.set('form');
  }

  showDetails(): void {
    this.view.set('details');
    if (Object.keys(this.fieldErrors()).length === 0) {
      this.showFieldErrors.set(false);
    }
  }

  reset(): void {
    this.draft.set(this.saved());
    this.saveProblem.set(null);
    this.showFieldErrors.set(false);
    this.showCopyProblem.set(false);
    this.copyEditing.set(false);
  }

  back(): void {
    if (this.view() === 'form') {
      this.showDetails();
      return;
    }
    this.leave(() => this.bookDialogService.close());
  }

  save(): void {
    if (Object.keys(this.fieldErrors()).length > 0) {
      this.showFieldErrors.set(true);
      return;
    }
    if (copyProblem(this.draft().copy)) {
      this.showCopyProblem.set(true);
      this.copyEditing.set(true);
      return;
    }
    this.saving.set(true);
    const draft = this.draft();
    const saved = this.saved();
    const coverChanged = this.changed().includes('photo');
    this.bookSeriesService
      .withSeriesId(draft)
      .pipe(
        map((withSeries) => patchRequestOf(withSeries, saved)),
        switchMap((request) => {
          const patched = this.bookApiService.patchBook(this.bookId, request);
          const withCover = coverChanged ? this.coverChange(draft) : of(null);
          return concat(patched, withCover).pipe(last());
        }),
        switchMap(() => this.bookApiService.book(this.bookId)),
      )
      .subscribe({
        next: (book) => this.afterSave(book),
        error: (error: unknown) => this.saveFailed(error),
      });
  }

  addNextPart(): void {
    const saved = this.saved();
    this.leave(() => this.bookDialogService.openNewBook(nextPartDraft(saved, saved.color)));
  }

  addNextVolume(): void {
    const saved = this.saved();
    this.leave(() => this.bookDialogService.openNewBook(nextVolumeDraft(saved, saved.color)));
  }

  duplicate(): void {
    this.leave(() => {
      if (this.duplicating()) {
        return;
      }
      const duplicateId = crypto.randomUUID();
      this.duplicating.set(true);
      this.bookApiService.duplicateBook(duplicateId, this.bookId).subscribe({
        next: (duplicate) => {
          this.duplicating.set(false);
          this.shelfService.refresh();
          this.toastService.show({
            messageKey: 'books.toast.duplicated',
            params: { title: duplicate.title ?? '' },
          });
          this.bookDialogService.openBook(duplicateId);
        },
        error: (error: unknown) => {
          this.duplicating.set(false);
          this.saveProblem.set(messageKeyOf(error));
        },
      });
    });
  }

  moveToTrash(): void {
    this.leave(() =>
      this.confirmService.ask({
        titleKey: 'books.trash.confirm.title',
        textKey: 'books.trash.confirm.text',
        params: { title: this.saved().title },
        cancelKey: 'app.cancel',
        confirmKey: 'books.trash.confirm.ok',
        danger: true,
        onConfirm: () => this.trashBook(),
      }),
    );
  }

  private trashBook(): void {
    const bookId = this.bookId;
    const title = this.saved().title;
    this.bookApiService.moveToTrash(bookId).subscribe({
      next: () => {
        this.bookDialogService.close();
        this.shelfService.refresh();
        this.toastService.show({
          messageKey: 'books.toast.trashed',
          params: { title },
          undo: () => this.restore(bookId, title),
        });
      },
      error: (error: unknown) => this.saveProblem.set(messageKeyOf(error)),
    });
  }

  private restore(bookId: string, title: string): void {
    this.bookApiService.restoreFromTrash(bookId).subscribe({
      next: () => {
        this.shelfService.refresh();
        this.toastService.show({ messageKey: 'books.toast.restored', params: { title } });
      },
      error: (error: unknown) => this.toastService.show({ messageKey: messageKeyOf(error) }),
    });
  }

  private leave(then: () => void): void {
    const changed = this.changed();
    if (changed.length === 0) {
      then();
      return;
    }
    this.confirmService.ask({
      titleKey: 'books.discard.title',
      textKey: 'books.discard.text',
      params: { title: this.saved().title, parts: this.describe(changed) },
      cancelKey: 'books.discard.back',
      confirmKey: 'books.discard.ok',
      danger: true,
      onConfirm: then,
    });
  }

  private describe(changed: DraftPart[]): string {
    return changed
      .map((part) => this.translocoService.translate(`books.change.${part}`))
      .join(', ');
  }

  private coverChange(draft: BookDraft): Observable<unknown> {
    const photo = draft.photo;
    if (photo.kind === 'chosen') {
      return this.bookApiService.changeCover(this.bookId, photo.file);
    }
    return photo.kind === 'none' ? this.bookApiService.removeCover(this.bookId) : of(null);
  }

  private acceptOpened(bookId: string, book: BookView): void {
    this.accept(book);
    if (this.seriesWalkService.isWalking(bookId)) {
      this.lookUpAtStart.set(true);
      this.view.set('form');
    }
  }

  private accept(book: BookView): void {
    const draft = draftOf(book, (coverId) => this.bookApiService.fullCoverUrl(coverId));
    this.saved.set(draft);
    this.draft.set(draft);
    this.loaded.set(true);
  }

  private afterSave(book: BookView): void {
    this.accept(book);
    this.saving.set(false);
    this.reset();
    this.view.set('details');
    this.shelfService.refresh();
    this.toastService.show({
      messageKey: 'books.toast.saved',
      params: { title: book.title ?? '' },
    });
    if (this.seriesWalkService.isWalking(this.bookId)) {
      this.seriesWalkService.next();
    }
  }

  private saveFailed(error: unknown): void {
    this.saving.set(false);
    this.saveProblem.set(messageKeyOf(error));
  }
}
