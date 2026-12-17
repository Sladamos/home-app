import { ChangeDetectionStrategy, Component, computed, inject, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { MoneyService } from '../shared/money.service';
import { OperationFilters, OperationShelf } from '../operations/operation-filters.service';
import { MoneyShare, SummaryService } from './summary.service';

export interface ChosenPurpose {
  readonly shelf: OperationShelf;
  readonly filters: Partial<OperationFilters>;
}

@Component({
  selector: 'app-purposes-chart',
  imports: [TranslocoDirective],
  template: `
    <section class="chart-card" data-testid="purposes-breakdown" *transloco="let t">
      <h2>{{ t('finance.field.purpose') }}</h2>
      @for (group of groups(); track group.key) {
        <div class="purpose-group">
          <h3>{{ t('finance.stat.' + group.key) }}</h3>
          <div class="segments" aria-hidden="true">
            @for (row of group.rows; track row.purpose) {
              <span [class]="row.purpose" [style.flex-grow]="row.amount"></span>
            }
          </div>
          <div class="chart-rows">
            @for (row of group.rows; track row.purpose) {
              @if (row.purpose === 'UNSPENT') {
                <div class="chart-row" [attr.data-testid]="group.key + '-' + row.purpose">
                  <i [class]="'dot ' + row.purpose"></i>
                  <span class="name">{{ t('finance.purpose.' + row.purpose) }}</span>
                  <b class="money">{{ moneyService.text(row.amount) }}</b>
                </div>
              } @else {
                <button
                  type="button"
                  class="chart-row"
                  [attr.data-testid]="group.key + '-' + row.purpose"
                  (click)="chosen.emit(choiceOf(group.shelf, row.purpose))"
                >
                  <i [class]="'dot ' + row.purpose"></i>
                  <span class="name">{{ t('finance.purpose.' + row.purpose) }}</span>
                  <b class="money">{{ moneyService.text(row.amount) }}</b>
                </button>
              }
            }
          </div>
        </div>
      }
    </section>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PurposesChart {
  private readonly summaryService = inject(SummaryService);
  protected readonly moneyService = inject(MoneyService);

  readonly chosen = output<ChosenPurpose>();

  protected choiceOf(shelf: OperationShelf, share: Exclude<MoneyShare, 'UNSPENT'>): ChosenPurpose {
    if (share === 'SAVED') {
      return { shelf: 'SAVINGS', filters: {} };
    }
    if (share === 'LENT') {
      return { shelf: 'ALL', filters: { debtRole: 'LENT' } };
    }
    return { shelf, filters: { purpose: share } };
  }

  protected readonly groups = computed(() =>
    [
      {
        key: 'spent',
        shelf: 'EXPENSE' as OperationShelf,
        rows: this.summaryService.outgoingByPurpose().filter(({ amount }) => amount > 0),
      },
      {
        key: 'income',
        shelf: 'INCOME' as OperationShelf,
        rows: this.summaryService.incomeByPurpose().filter(({ amount }) => amount > 0),
      },
    ].filter(({ rows }) => rows.length > 0),
  );
}
