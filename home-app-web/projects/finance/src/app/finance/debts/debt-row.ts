import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { OperationBadge } from '../operations/operation-badge';
import { OperationTextService } from '../operations/operation-text.service';
import { MoneyService } from '../shared/money.service';
import { Debt } from './debt.service';

@Component({
  selector: 'app-debt-row',
  imports: [OperationBadge, TranslocoDirective],
  template: `
    <div
      [class]="'op-row ' + debt().loan.type"
      [attr.data-testid]="debt().left > 0 ? 'debt' : 'settled-debt'"
      *transloco="let t"
    >
      <button
        type="button"
        class="operation"
        data-testid="open-debt"
        (click)="financeDialogService.openDebt(debt().loan.id)"
      >
        <app-operation-badge [operation]="debt().loan" />
        <span class="what">
          <b>{{ debt().loan.person }}</b>
          <span>{{ details() }}</span>
        </span>
        <span class="tags">
          <span class="tag" [class.late]="debt().late">{{ t(statusKey(), { date: due() }) }}</span>
        </span>
        <span class="sum">
          <b class="money" [class.in]="sign() === '+'">{{ amount() }}</b>
          @if (debt().settled > 0 && debt().left > 0) {
            <span>{{ t('finance.debt.left', { amount: moneyService.text(debt().left) }) }}</span>
          }
        </span>
      </button>
      @if (debt().left > 0) {
        <button
          type="button"
          class="btn"
          data-testid="settle"
          (click)="financeDialogService.settleDebt(debt().loan.id)"
        >
          {{ t('finance.debt.settle') }}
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
export class DebtRow {
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly moneyService = inject(MoneyService);
  private readonly operationTextService = inject(OperationTextService);
  private readonly localFormatService = inject(LocalFormatService);

  readonly debt = input.required<Debt>();
  protected readonly sign = computed(() => this.operationTextService.signOf(this.debt().loan));
  protected readonly amount = computed(
    () => `${this.sign()}${this.moneyService.text(this.debt().loan.amount)}`,
  );
  protected readonly due = computed(() => {
    const { dueDate } = this.debt().loan;
    return dueDate ? this.localFormatService.longDate(dueDate) : '';
  });
  protected readonly details = computed(() => {
    const { loan } = this.debt();
    const date = this.localFormatService.longDate(loan.date);
    return `${date} · ${this.operationTextService.detailsOf(loan)}`;
  });
  protected readonly statusKey = computed(() => {
    const { left, late, converted, loan } = this.debt();
    if (left <= 0) {
      return converted ? 'finance.debt.status.converted' : 'finance.debt.status.settled';
    }
    if (late) {
      return 'finance.debt.status.late';
    }
    return loan.dueDate ? 'finance.debt.status.due' : 'finance.debt.status.withoutDue';
  });
}
