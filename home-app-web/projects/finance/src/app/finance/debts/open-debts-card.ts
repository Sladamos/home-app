import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { LOAN_TYPES } from '../data/finance-models';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { MoneyService } from '../shared/money.service';
import { Debt, DebtService } from './debt.service';

const SHOWN_DEBTS = 3;

@Component({
  selector: 'app-open-debts-card',
  imports: [RouterLink, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @for (group of groups(); track group.type) {
        <section class="chart-card" [attr.data-testid]="'open-debts-' + group.type">
          <a class="card-head" routerLink="/debts" data-testid="all-debts">
            <h2>{{ t('finance.type.' + group.type) }}</h2>
            <b class="money">{{ moneyService.text(group.left) }}</b>
          </a>
          <div class="chart-rows">
            @for (debt of group.shown; track debt.loan.id) {
              <button
                type="button"
                class="chart-row"
                data-testid="open-debt"
                (click)="financeDialogService.openDebt(debt.loan.id)"
              >
                <span class="name">{{ debt.loan.person }}</span>
                @if (debt.loan.dueDate) {
                  <span class="tag" [class.late]="debt.late">{{
                    t(debt.late ? 'finance.debt.status.late' : 'finance.debt.status.due', {
                      date: localFormatService.longDate(debt.loan.dueDate),
                    })
                  }}</span>
                }
                <b class="money">{{ moneyService.text(debt.left) }}</b>
              </button>
            }
            @if (group.hidden) {
              <a class="chart-row" routerLink="/debts" data-testid="more-debts">{{
                t('finance.debt.more', { count: group.hidden })
              }}</a>
            }
          </div>
        </section>
      }
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OpenDebtsCard {
  private readonly debtService = inject(DebtService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly moneyService = inject(MoneyService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly groups = computed(() =>
    LOAN_TYPES.map((type) => {
      const debts = this.mostUrgentFirst(this.debtService.openOf(type));
      return {
        type,
        left: debts.reduce((sum, debt) => sum + debt.left, 0),
        shown: debts.slice(0, SHOWN_DEBTS),
        hidden: Math.max(0, debts.length - SHOWN_DEBTS),
      };
    }).filter(({ shown }) => shown.length > 0),
  );

  private mostUrgentFirst(debts: readonly Debt[]): Debt[] {
    const withDueDate = debts.filter(({ loan }) => loan.dueDate !== '');
    const withoutDueDate = debts.filter(({ loan }) => loan.dueDate === '');
    return withDueDate
      .sort((first, second) => first.loan.dueDate.localeCompare(second.loan.dueDate))
      .concat(withoutDueDate);
  }
}
