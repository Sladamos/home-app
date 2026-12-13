import { ChangeDetectionStrategy, Component, inject, output } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { OperationFilters } from '../operations/operation-filters.service';
import { FinanceIcon } from '../shared/finance-icon';
import { MoneyService } from '../shared/money.service';
import { LimitService, LimitUse } from './limit.service';

const FULL = 100;

@Component({
  selector: 'app-limits-card',
  imports: [AppIcon, FinanceIcon, TranslocoDirective],
  template: `
    <section class="chart-card limits-card" data-testid="limits" *transloco="let t">
      <div class="card-head">
        <h2>{{ t('finance.limit.title') }}</h2>
        <button
          type="button"
          class="btn"
          data-testid="edit-limits"
          (click)="financeDialogService.setLimits()"
        >
          <app-icon name="edit" />{{ t('finance.limit.change') }}
        </button>
      </div>
      <div class="limit-uses">
        @for (use of limitService.uses(); track use.kind?.id) {
          <button
            type="button"
            [class]="'limit-use ' + use.state"
            data-testid="limit"
            (click)="chosen.emit(filtersOf(use))"
          >
            @if (use.kind; as kind) {
              <app-finance-icon [name]="kind.icon" />
            } @else {
              <i class="dot WANT"></i>
            }
            <span class="name">{{ use.kind?.name ?? t('finance.purpose.WANT') }}</span>
            <span class="money"
              ><b>{{ moneyService.text(use.spent) }}</b> / {{ moneyService.text(use.limit) }}</span
            >
            <span class="track"><span [style.width.%]="widthOf(use)"></span></span>
            <span class="state">{{
              t('finance.limit.state.' + use.state, { amount: differenceOf(use) })
            }}</span>
          </button>
        }
      </div>
    </section>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LimitsCard {
  protected readonly limitService = inject(LimitService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly moneyService = inject(MoneyService);

  readonly chosen = output<Partial<OperationFilters>>();

  protected widthOf({ share }: LimitUse): number {
    return Math.min(FULL, Math.max(0, share));
  }

  protected differenceOf({ limit, spent }: LimitUse): string {
    return this.moneyService.text(Math.abs(limit - spent));
  }

  protected filtersOf({ kind }: LimitUse): Partial<OperationFilters> {
    return kind ? { kindId: kind.id } : { purpose: 'WANT' };
  }
}
