import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceIcon } from '../shared/finance-icon';
import { MoneyService } from '../shared/money.service';

@Component({
  selector: 'app-expense-templates-page',
  imports: [AppIcon, FinanceIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('finance.template.many') }}</h2>
        <button
          type="button"
          class="btn primary"
          data-testid="add-template"
          (click)="financeDialogService.openExpenseTemplate(null)"
        >
          <app-icon name="plus" />{{ t('finance.template.add') }}
        </button>
      </div>
      @if (rows().length) {
        <div class="things">
          @for (row of rows(); track row.id) {
            <div class="thing" data-testid="template-row">
              <span class="badge"><app-finance-icon [name]="row.icon" /></span>
              <span class="what">
                <b>{{ row.title }}</b>
                <span>{{ row.details }}</span>
              </span>
              <span [class]="'tag ' + row.purpose">{{ t('finance.purpose.' + row.purpose) }}</span>
              <strong class="money">{{ moneyService.text(row.amount) }}</strong>
              <button
                type="button"
                class="btn"
                data-testid="edit-template"
                (click)="financeDialogService.openExpenseTemplate(row.id)"
              >
                <app-icon name="edit" />{{ t('finance.edit') }}
              </button>
            </div>
          }
        </div>
      } @else {
        <div class="empty" data-testid="no-templates">
          <strong>{{ t('finance.template.none') }}</strong>
        </div>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ExpenseTemplatesPage {
  private readonly financeService = inject(FinanceService);
  private readonly financePlanService = inject(FinancePlanService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly moneyService = inject(MoneyService);

  protected readonly rows = computed(() =>
    this.financePlanService.expenseTemplates().map((template) => {
      const kind = this.financeService.kindOf(template.kindId);
      const account = this.financeService.accountOf(template.accountId);
      const details = [template.shop, kind?.name, account?.name].filter(Boolean).join(' · ');
      return { ...template, details, icon: kind?.icon ?? 'bag' };
    }),
  );
}
