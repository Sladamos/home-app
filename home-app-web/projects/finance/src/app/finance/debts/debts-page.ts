import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { LOAN_TYPES } from '../data/finance-models';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { DebtRow } from './debt-row';
import { DebtService } from './debt.service';

@Component({
  selector: 'app-debts-page',
  imports: [AppIcon, DebtRow, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('finance.debt.many') }}</h2>
        <button
          type="button"
          class="btn primary"
          data-testid="add-debt"
          (click)="financeDialogService.addOperation('LENT')"
        >
          <app-icon name="plus" />{{ t('finance.debt.add') }}
        </button>
      </div>
      @for (group of groups(); track group.type) {
        <section [class]="'debt-group ' + group.type" [attr.data-testid]="'debts-' + group.type">
          <div class="group-head">
            <h3>{{ t('finance.type.' + group.type) }}</h3>
          </div>
          @for (debt of group.debts; track debt.loan.id) {
            <app-debt-row [debt]="debt" />
          }
        </section>
      } @empty {
        <div class="empty" data-testid="no-debts">
          <strong>{{ t('finance.debt.none') }}</strong>
        </div>
      }
      @if (debtService.closed().length) {
        <section class="settled-debts">
          <button
            type="button"
            class="link-btn"
            data-testid="toggle-settled"
            [attr.aria-expanded]="showsClosed()"
            (click)="showsClosed.set(!showsClosed())"
          >
            {{
              showsClosed()
                ? t('finance.debt.hideSettled')
                : t('finance.debt.showSettled', { count: debtService.closed().length })
            }}
          </button>
          @if (showsClosed()) {
            @for (debt of debtService.closed(); track debt.loan.id) {
              <app-debt-row [debt]="debt" />
            }
          }
        </section>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DebtsPage {
  protected readonly debtService = inject(DebtService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly showsClosed = signal(false);
  protected readonly groups = computed(() =>
    LOAN_TYPES.map((type) => ({ type, debts: this.debtService.openOf(type) })).filter(
      ({ debts }) => debts.length > 0,
    ),
  );
}
