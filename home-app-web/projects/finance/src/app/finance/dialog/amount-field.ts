import { A11yModule } from '@angular/cdk/a11y';
import { ChangeDetectionStrategy, Component, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AmountSum } from '../shared/amount-sum';

@Component({
  selector: 'app-amount-field',
  imports: [AmountSum, A11yModule, TranslocoDirective],
  template: `
    <div class="f" [class.err]="error()" *transloco="let t">
      <label for="amount">{{ t('finance.field.amount') }}</label>
      <div class="amount-field">
        <input
          id="amount"
          appAmountSum
          inputmode="decimal"
          autocomplete="off"
          cdkFocusInitial
          data-testid="amount"
          [value]="value()"
          (input)="write($event)"
        />
        <span aria-hidden="true">{{ t('finance.currency') }}</span>
      </div>
      @if (error(); as problem) {
        <span class="msg" role="alert">{{ t(problem, errorParams()) }}</span>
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
export class AmountField {
  readonly value = input.required<string>();
  readonly error = input<string | undefined>();
  readonly errorParams = input<Record<string, string>>({});
  readonly valueChange = output<string>();

  protected write(event: Event): void {
    this.valueChange.emit((event.target as HTMLInputElement).value);
  }
}
