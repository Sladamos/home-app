import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  linkedSignal,
  signal,
} from '@angular/core';
import { Observable, concat, of } from 'rxjs';
import { last, switchMap } from 'rxjs/operators';
import { ToastService } from '../../core/toast/toast.service';
import { BookApiService } from '../data/book-api.service';
import { STARTING_COVER_COLORS } from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { BookSeriesService } from '../series/book-series.service';
import { ShelfService } from '../shelf/shelf.service';
import { BookDialogService } from './book-dialog.service';
import { BookDraft, emptyDraft, newBookErrors, putRequestOf } from './book-draft';
import { BookForm } from './book-form';

@Component({
  selector: 'app-new-book-dialog',
  imports: [A11yModule, BookForm],
  template: `
    <div class="scrim">
      <div
        class="dialog narrow"
        role="dialog"
        aria-modal="true"
        aria-labelledby="book-dialog-title"
        data-testid="new-book-dialog"
        cdkTrapFocus
        [cdkTrapFocusAutoCapture]="true"
      >
        <app-book-form
          mode="new"
          [lookUpAtStart]="lookUpAtStart()"
          [draft]="draft()"
          [errors]="submitted() ? errors() : {}"
          [saving]="saving()"
          [problem]="problem()"
          (draftChange)="draft.set($event)"
          (submitted)="add()"
          (cancelled)="bookDialogService.close()"
        />
      </div>
    </div>
  `,
  host: { '(click)': 'onScrimClick($event)', '(document:keydown.escape)': 'onEscape($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class NewBookDialog {
  protected readonly bookDialogService = inject(BookDialogService);
  private readonly bookApiService = inject(BookApiService);
  private readonly shelfService = inject(ShelfService);
  private readonly toastService = inject(ToastService);
  private readonly bookSeriesService = inject(BookSeriesService);
  private readonly bookId = crypto.randomUUID();

  readonly prefill = input<BookDraft | null>(null);
  readonly lookUpAtStart = input(false);

  protected readonly draft = linkedSignal<BookDraft>(
    () =>
      this.prefill() ??
      emptyDraft(STARTING_COVER_COLORS[Math.floor(Math.random() * STARTING_COVER_COLORS.length)]),
  );
  protected readonly submitted = signal(false);
  protected readonly saving = signal(false);
  protected readonly problem = signal<string | null>(null);
  protected readonly errors = computed(() => newBookErrors(this.draft()));

  protected add(): void {
    this.submitted.set(true);
    if (Object.keys(this.errors()).length > 0) {
      return;
    }
    this.saving.set(true);
    const bookId = this.bookId;
    const draft = this.draft();
    this.bookSeriesService
      .withSeriesId(draft)
      .pipe(
        switchMap((withSeries) => {
          const created = this.bookApiService.putBook(bookId, putRequestOf(withSeries));
          return concat(created, this.coverOf(bookId, withSeries)).pipe(last());
        }),
      )
      .subscribe({
        next: () => this.added(draft.title.trim()),
        error: (error: unknown) => {
          this.saving.set(false);
          this.problem.set(messageKeyOf(error));
        },
      });
  }

  protected onEscape(event: Event): void {
    if (event.defaultPrevented) {
      return;
    }
    event.preventDefault();
    this.bookDialogService.close();
  }

  protected onScrimClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('scrim')) {
      this.bookDialogService.close();
    }
  }

  private coverOf(bookId: string, draft: BookDraft): Observable<unknown> {
    const photo = draft.photo;
    return photo.kind === 'chosen' ? this.bookApiService.changeCover(bookId, photo.file) : of(null);
  }

  private added(title: string): void {
    this.bookDialogService.closeAfterAdding();
    this.shelfService.refresh();
    this.toastService.show({ messageKey: 'books.toast.added', params: { title } });
  }
}
