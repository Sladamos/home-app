import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { ExpenseKind } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { LimitService } from '../limits/limit.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';

@Component({
  selector: 'app-kinds-page',
  imports: [AppIcon, FinanceIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('finance.kinds.title') }}</h2>
        <div class="page-actions">
          <button
            type="button"
            class="btn"
            data-testid="edit-limits"
            (click)="financeDialogService.setLimits()"
          >
            {{ t('finance.limit.monthly') }}
          </button>
          <button
            type="button"
            class="btn primary"
            data-testid="add-kind"
            (click)="financeDialogService.openExpenseKind(null)"
          >
            <app-icon name="plus" />{{ t('finance.kinds.add') }}
          </button>
        </div>
      </div>
      <div class="things">
        @for (kind of financeService.activeKinds(); track kind.id) {
          <div class="thing" data-testid="kind">
            <span class="badge"><app-finance-icon [name]="kind.icon" /></span>
            <span class="what">
              <b>{{ kind.name }}</b>
              @if (limitService.monthlyLimitOf(kind.id); as limit) {
                <span>{{ t('finance.limit.ofKind', { amount: moneyService.text(limit) }) }}</span>
              }
            </span>
            <span [class]="'tag ' + kind.purpose">{{ t('finance.purpose.' + kind.purpose) }}</span>
            <button
              type="button"
              class="btn"
              data-testid="edit-kind"
              (click)="financeDialogService.openExpenseKind(kind.id)"
            >
              <app-icon name="edit" />{{ t('finance.edit') }}
            </button>
          </div>
        }
      </div>
      @if (archived().length) {
        <div class="group-head">
          <h3>{{ t('finance.archived') }}</h3>
        </div>
        <div class="things">
          @for (kind of archived(); track kind.id) {
            <div class="thing archived" data-testid="archived-kind">
              <span class="badge"><app-finance-icon [name]="kind.icon" /></span>
              <span class="what">
                <b>{{ kind.name }}</b>
              </span>
              <button type="button" class="btn" data-testid="restore" (click)="restore(kind)">
                {{ t('finance.restore') }}
              </button>
            </div>
          }
        </div>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class KindsPage {
  protected readonly financeService = inject(FinanceService);
  protected readonly limitService = inject(LimitService);
  protected readonly moneyService = inject(MoneyService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  private readonly financeSavingService = inject(FinanceSavingService);
  protected readonly archived = computed(() =>
    this.financeService.kinds().filter((kind) => kind.archived),
  );

  protected restore(kind: ExpenseKind): void {
    const restoring = this.financeService.saveKind({ ...kind, archived: false });
    this.financeSavingService.save(restoring, () => undefined);
  }
}
