import { A11yModule } from '@angular/cdk/a11y';
import { CdkScrollable } from '@angular/cdk/scrolling';
import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  untracked,
} from '@angular/core';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { MissingData } from '../data/book-models';
import { BookWalkService } from '../walk/book-walk.service';
import { BookDetails } from './book-details';
import { BookDraft } from './book-draft';
import { BookEditorService } from './book-editor.service';
import { BookForm } from './book-form';
import { AppIcon, ConfirmService } from '@home-app/shell';

@Component({
  selector: 'app-book-dialog',
  imports: [A11yModule, AppIcon, BookDetails, BookForm, CdkScrollable, TranslocoDirective],
  providers: [BookEditorService],
  template: `
    <ng-container *transloco="let t">
      <div class="scrim">
        <div
          class="dialog"
          [class.narrow]="editor.view() === 'form'"
          role="dialog"
          aria-modal="true"
          aria-labelledby="book-dialog-title"
          data-testid="book-dialog"
          cdkScrollable
          cdkTrapFocus
          [cdkTrapFocusAutoCapture]="true"
        >
          @if (walkStep(); as step) {
            <div
              class="walk-bar"
              data-testid="book-walk"
              role="group"
              [attr.aria-label]="t('books.walk.label')"
            >
              <div class="walk-text">
                <strong>{{
                  t('books.walk.progress', { number: step.number, count: step.count })
                }}</strong>
                @if (step.purpose.kind === 'series') {
                  <span>{{ t('books.walk.series', { series: step.purpose.seriesName }) }}</span>
                } @else {
                  <span>{{ t('books.walk.' + step.purpose.kind) }}</span>
                }
                @if (step.book.missing?.length) {
                  <span class="walk-note" data-testid="book-walk-missing">{{
                    t('books.walk.missing', { data: missingNames(step.book.missing) })
                  }}</span>
                }
                @if (editor.loaded() && !editor.draft().isbn.trim()) {
                  <span class="walk-note" data-testid="book-walk-no-isbn">{{
                    t('books.walk.noIsbn')
                  }}</span>
                }
                @if (editor.saveProblem(); as problem) {
                  <span class="note save-err" role="alert">{{ t(problem) }}</span>
                }
              </div>
              <div class="walk-actions">
                <button
                  type="button"
                  class="btn text"
                  data-testid="book-walk-stop"
                  (click)="walk.stop()"
                >
                  {{ t('books.walk.stop') }}
                </button>
                <button
                  type="button"
                  class="btn"
                  data-testid="book-walk-skip"
                  [disabled]="editor.saving()"
                  (click)="editor.skip()"
                >
                  {{ t('books.walk.skip') }}
                </button>
                <button
                  type="button"
                  class="btn primary"
                  data-testid="book-walk-next"
                  [disabled]="editor.saving() || !editor.loaded()"
                  (click)="editor.saveAndGoOn()"
                >
                  {{ t(walkNextKey()) }}
                  <app-icon name="next" />
                </button>
              </div>
            </div>
          }
          @if (editor.loaded()) {
            @if (editor.view() === 'details') {
              <app-book-details />
            } @else {
              <app-book-form
                mode="edit"
                [draft]="editor.draft()"
                [errors]="editor.showFieldErrors() ? editor.fieldErrors() : {}"
                [changed]="editor.changed()"
                [lookUpAtStart]="editor.lookUpAtStart()"
                [walking]="!!walkStep()"
                (lookupStarted)="editor.lookUpAtStart.set(false)"
                (draftChange)="changeDraft($event)"
                (submitted)="editor.showDetails()"
                (cancelled)="editor.showDetails()"
              />
            }
          } @else if (editor.loadProblem(); as problem) {
            <div class="dialog-loading" role="alert">
              <h2 id="book-dialog-title">{{ t(problem) }}</h2>
              <button type="button" class="btn" (click)="editor.back()">
                {{ t('app.close') }}
              </button>
            </div>
          } @else {
            <div class="dialog-loading" role="status">
              <h2 id="book-dialog-title">{{ t('books.loading') }}</h2>
            </div>
          }
        </div>
      </div>
    </ng-container>
  `,
  host: { '(click)': 'onScrimClick($event)', '(document:keydown.escape)': 'onEscape($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BookDialog {
  protected readonly editor = inject(BookEditorService);
  protected readonly walk = inject(BookWalkService);
  private readonly confirmService = inject(ConfirmService);
  private readonly translocoService = inject(TranslocoService);

  readonly bookId = input.required<string>();

  protected readonly walkStep = computed(() => {
    const step = this.walk.step();
    return step?.book.id === this.bookId() ? step : null;
  });
  protected readonly walkNextKey = computed(() => {
    const last = this.walkStep()?.last ?? false;
    if (this.editor.dirty()) {
      return last ? 'books.walk.saveFinish' : 'books.walk.saveNext';
    }
    return last ? 'books.walk.finish' : 'books.walk.next';
  });

  constructor() {
    effect(() => {
      const bookId = this.bookId();
      untracked(() => this.editor.open(bookId));
    });
  }

  protected missingNames(missing: readonly MissingData[]): string {
    return missing
      .map((data) => this.translocoService.translate(`books.complete.data.${data}`))
      .join(', ');
  }

  protected changeDraft(draft: BookDraft): void {
    this.editor.changeDraft(draft);
  }

  protected onEscape(event: Event): void {
    if (event.defaultPrevented || this.confirmService.current()) {
      return;
    }
    event.preventDefault();
    this.editor.back();
  }

  protected onScrimClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('scrim')) {
      this.editor.back();
    }
  }
}
