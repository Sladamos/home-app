import { A11yModule } from '@angular/cdk/a11y';
import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ConfirmService } from './confirm.service';

@Component({
  selector: 'app-confirm-host',
  imports: [A11yModule, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (confirmService.current(); as question) {
        <div class="confirm-scrim">
          <div
            class="confirm-box"
            role="alertdialog"
            aria-modal="true"
            aria-labelledby="confirm-title"
            aria-describedby="confirm-text"
            cdkTrapFocus
            [cdkTrapFocusAutoCapture]="true"
            data-testid="confirm"
          >
            <h2 id="confirm-title">{{ t(question.titleKey, question.params) }}</h2>
            <p id="confirm-text">{{ t(question.textKey, question.params) }}</p>
            @for (option of question.options ?? []; track option.id) {
              <label class="check">
                <input
                  type="checkbox"
                  [attr.data-testid]="'confirm-option-' + option.id"
                  [checked]="confirmService.checkedOptions().has(option.id)"
                  (change)="confirmService.toggleOption(option.id)"
                />
                {{ t(option.labelKey) }}
              </label>
            }
            <div class="d-actions">
              <button type="button" class="btn" (click)="confirmService.cancel()">
                {{ t(question.cancelKey) }}
              </button>
              <button
                type="button"
                class="btn"
                cdkFocusInitial
                [class.solid-danger]="question.danger"
                [class.primary]="!question.danger"
                (click)="confirmService.confirm()"
              >
                {{ t(question.confirmKey) }}
              </button>
            </div>
          </div>
        </div>
      }
    </ng-container>
  `,
  host: { '(click)': 'onScrimClick($event)', '(document:keydown.escape)': 'onEscape($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ConfirmHost {
  protected readonly confirmService = inject(ConfirmService);

  protected onEscape(event: Event): void {
    if (!this.confirmService.current()) {
      return;
    }
    event.preventDefault();
    this.confirmService.cancel();
  }

  protected onScrimClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('confirm-scrim')) {
      this.confirmService.cancel();
    }
  }
}
