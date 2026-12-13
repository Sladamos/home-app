import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceIcon } from '../shared/finance-icon';
import { MoneyService } from '../shared/money.service';

@Component({
  selector: 'app-recurring-expenses-page',
  imports: [AppIcon, FinanceIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('finance.recurring.many') }}</h2>
        <button
          type="button"
          class="btn primary"
          data-testid="add-recurring"
          (click)="financeDialogService.openRecurringExpense(null)"
        >
          <app-icon name="plus" />{{ t('finance.recurring.add') }}
        </button>
      </div>
      @if (rows().length) {
        <p class="count" data-testid="recurring-sum">
          {{ t('finance.recurring.monthly', { amount: moneyService.text(sum()) }) }}
        </p>
        <div class="things">
          @for (row of rows(); track row.id) {
            <div class="thing" data-testid="recurring">
              <span class="badge"><app-finance-icon [name]="row.icon" /></span>
              <span class="what">
                <b>{{ row.title }}</b>
                <span
                  >{{ row.account }} · {{ t('finance.recurring.next', { date: row.date }) }}</span
                >
              </span>
              <span [class]="'tag ' + row.purpose">{{ t('finance.purpose.' + row.purpose) }}</span>
              <strong class="money">{{ moneyService.text(row.amount) }}</strong>
              <button
                type="button"
                class="btn"
                data-testid="edit-recurring"
                (click)="financeDialogService.openRecurringExpense(row.id)"
              >
                <app-icon name="edit" />{{ t('finance.edit') }}
              </button>
            </div>
          }
        </div>
      } @else {
        <div class="empty" data-testid="no-recurring">
          <strong>{{ t('finance.recurring.none') }}</strong>
        </div>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RecurringExpensesPage {
  private readonly financeService = inject(FinanceService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly localFormatService = inject(LocalFormatService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly moneyService = inject(MoneyService);

  protected readonly rows = computed(() =>
    [...this.financePlanService.recurringExpenses()]
      .sort((first, second) => first.nextDate.localeCompare(second.nextDate))
      .map((recurringExpense) => ({
        ...recurringExpense,
        icon: this.financeService.kindOf(recurringExpense.kindId)?.icon ?? 'bag',
        account: this.financeService.accountOf(recurringExpense.accountId)?.name ?? '',
        date: this.localFormatService.longDate(recurringExpense.nextDate),
      })),
  );
  protected readonly sum = computed(() => this.rows().reduce((sum, { amount }) => sum + amount, 0));
}
