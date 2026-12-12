import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinanceService } from '../data/finance.service';

@Component({
  selector: 'app-account-select',
  imports: [TranslocoDirective],
  template: `
    <div class="f" [class.err]="error()" *transloco="let t">
      <label [attr.for]="fieldId()">{{ t('finance.field.' + fieldId()) }}</label>
      <select [id]="fieldId()" [attr.data-testid]="fieldId()" (change)="choose($event)">
        <option value="" hidden [selected]="!chosen()">{{ t('finance.choose') }}</option>
        @for (account of accounts(); track account.id) {
          <option [value]="account.id" [selected]="chosen() === account.id">
            {{ account.name }}
          </option>
        }
      </select>
      @if (error(); as problem) {
        <span class="msg" role="alert">{{ t(problem) }}</span>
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
export class AccountSelect {
  private readonly financeService = inject(FinanceService);

  readonly fieldId = input.required<'from' | 'to'>();
  readonly chosen = input.required<string>();
  readonly error = input<string | undefined>();
  readonly chosenChange = output<string>();
  protected readonly accounts = computed(() =>
    this.financeService
      .accounts()
      .filter((account) => !account.archived || account.id === this.chosen()),
  );

  protected choose(event: Event): void {
    this.chosenChange.emit((event.target as HTMLSelectElement).value);
  }
}
