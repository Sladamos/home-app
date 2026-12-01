import { A11yModule } from '@angular/cdk/a11y';
import { CdkScrollable } from '@angular/cdk/scrolling';
import {
  ChangeDetectionStrategy,
  Component,
  effect,
  inject,
  input,
  untracked,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ConfirmService } from '../../core/confirm/confirm.service';
import { BookDetails } from './book-details';
import { BookDraft } from './book-draft';
import { BookEditorService } from './book-editor.service';
import { BookForm } from './book-form';

@Component({
  selector: 'app-book-dialog',
  imports: [A11yModule, BookDetails, BookForm, CdkScrollable, TranslocoDirective],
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
          @if (editor.loaded()) {
            @if (editor.view() === 'details') {
              <app-book-details />
            } @else {
              <app-book-form
                mode="edit"
                [draft]="editor.draft()"
                [errors]="editor.showFieldErrors() ? editor.fieldErrors() : {}"
                [changed]="editor.changed()"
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
  private readonly confirmService = inject(ConfirmService);

  readonly bookId = input.required<string>();

  constructor() {
    effect(() => {
      const bookId = this.bookId();
      untracked(() => this.editor.open(bookId));
    });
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
