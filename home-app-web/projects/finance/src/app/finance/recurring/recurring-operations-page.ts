import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { IncomeStep, RecurringType } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceIcon } from '../shared/finance-icon';
import { MoneyService } from '../shared/money.service';

interface RecurringRow {
  readonly type: RecurringType;
  readonly id: string;
  readonly title: string;
  readonly amount: number;
  readonly icon: string;
  readonly account: string;
  readonly nextDate: string;
  readonly date: string;
  readonly tagClass: string;
  readonly tagKey: string;
  readonly steps: readonly StepText[];
}

interface StepText {
  readonly amount: string;
  readonly account: string;
  readonly purposeKey: string;
}

@Component({
  selector: 'app-recurring-operations-page',
  imports: [AppIcon, FinanceIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('finance.recurring.many') }}</h2>
        <button
          type="button"
          class="btn primary"
          data-testid="add-recurring"
          (click)="financeDialogService.openRecurring('EXPENSE', null)"
        >
          <app-icon name="plus" />{{ t('finance.recurring.add') }}
        </button>
      </div>
      @if (rows().length) {
        <p class="count" data-testid="recurring-sum">
          @if (incomeSum()) {
            {{ t('finance.recurring.monthlyIncome', { amount: moneyService.text(incomeSum()) }) }}
          }
          @if (incomeSum() && expenseSum()) {
            ·
          }
          @if (expenseSum()) {
            {{ t('finance.recurring.monthly', { amount: moneyService.text(expenseSum()) }) }}
          }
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
                @if (row.steps.length) {
                  <span data-testid="recurring-steps">
                    @for (step of row.steps; track $index) {
                      @if (!$first) {
                        ·
                      }
                      @if (step.purposeKey) {
                        {{
                          t('finance.recurring.steps.assignAs', {
                            amount: step.amount,
                            purpose: t(step.purposeKey),
                          })
                        }}
                      } @else {
                        {{
                          t('finance.recurring.steps.transferTo', {
                            amount: step.amount,
                            account: step.account,
                          })
                        }}
                      }
                    }
                  </span>
                }
              </span>
              <span [class]="'tag ' + row.tagClass">{{ t(row.tagKey) }}</span>
              <strong class="money" [class.in]="row.type === 'INCOME'">{{
                moneyService.text(row.amount)
              }}</strong>
              <button
                type="button"
                class="btn"
                data-testid="edit-recurring"
                (click)="financeDialogService.openRecurring(row.type, row.id)"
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
export class RecurringOperationsPage {
  private readonly financeService = inject(FinanceService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly localFormatService = inject(LocalFormatService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly moneyService = inject(MoneyService);

  private readonly expenseRows = computed(() =>
    this.financePlanService.recurringExpenses().map((recurringExpense): RecurringRow => ({
      type: 'EXPENSE',
      id: recurringExpense.id,
      title: recurringExpense.title,
      amount: recurringExpense.amount,
      icon: this.financeService.kindOf(recurringExpense.kindId)?.icon ?? 'bag',
      account: this.financeService.accountOf(recurringExpense.accountId)?.name ?? '',
      nextDate: recurringExpense.nextDate,
      date: this.localFormatService.longDate(recurringExpense.nextDate),
      tagClass: recurringExpense.purpose,
      tagKey: `finance.purpose.${recurringExpense.purpose}`,
      steps: [],
    })),
  );
  private readonly incomeRows = computed(() =>
    this.financePlanService.recurringIncomes().map((recurringIncome): RecurringRow => ({
      type: 'INCOME',
      id: recurringIncome.id,
      title: recurringIncome.title,
      amount: recurringIncome.amount,
      icon: 'cash',
      account: this.financeService.accountOf(recurringIncome.accountId)?.name ?? '',
      nextDate: recurringIncome.nextDate,
      date: this.localFormatService.longDate(recurringIncome.nextDate),
      tagClass: '',
      tagKey: `finance.source.${recurringIncome.source}`,
      steps: recurringIncome.steps.map((step) => this.stepTextOf(step)),
    })),
  );
  protected readonly rows = computed(() =>
    [...this.incomeRows(), ...this.expenseRows()].sort((first, second) =>
      first.nextDate.localeCompare(second.nextDate),
    ),
  );
  protected readonly expenseSum = computed(() =>
    this.expenseRows().reduce((sum, { amount }) => sum + amount, 0),
  );
  protected readonly incomeSum = computed(() =>
    this.incomeRows().reduce((sum, { amount }) => sum + amount, 0),
  );

  private stepTextOf(step: IncomeStep): StepText {
    const amount = this.moneyService.text(step.amount);
    const account = this.financeService.accountOf(step.accountId ?? null)?.name ?? '';
    const purposeKey = step.type === 'ASSIGNMENT' ? `finance.purpose.${step.purpose}` : '';
    return { amount, account, purposeKey };
  }
}
