import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Purpose } from '../data/finance-models';

@Component({
  selector: 'app-purpose-chips',
  imports: [TranslocoDirective],
  template: `
    <div class="purpose-chips" role="group" [attr.aria-label]="label()" *transloco="let t">
      @for (purpose of purposes(); track purpose) {
        <button
          type="button"
          [class]="'purpose-chip ' + purpose"
          [attr.data-testid]="testIdPrefix() + purpose"
          [attr.aria-pressed]="chosen() === purpose"
          (click)="chosenChange.emit(purpose)"
        >
          {{ t('finance.purpose.' + purpose) }}
        </button>
      }
    </div>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PurposeChips<T extends Purpose> {
  readonly purposes = input.required<readonly T[]>();
  readonly chosen = input.required<T | ''>();
  readonly label = input.required<string>();
  readonly testIdPrefix = input.required<string>();
  readonly chosenChange = output<T>();
}
