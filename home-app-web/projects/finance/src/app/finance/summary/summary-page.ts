import { NgTemplateOutlet } from '@angular/common';
import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { ExpensePurpose, PURPOSES } from '../data/finance-models';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import {
  OperationFilters,
  OperationFiltersService,
  OperationShelf,
} from '../operations/operation-filters.service';
import { PeriodPicker } from '../period/period-picker';
import { FinanceIcon } from '../shared/finance-icon';
import { MoneyService } from '../shared/money.service';
import { AccountPools, PeriodSums, SummaryService } from './summary.service';

interface SummaryStat {
  readonly key: keyof PeriodSums;
  readonly shelf: OperationShelf | null;
  readonly amount: number;
  readonly previous: number | null;
}

const SHELVES: readonly (readonly [keyof PeriodSums, OperationShelf | null])[] = [
  ['income', 'INCOME'],
  ['spent', 'EXPENSE'],
  ['saved', 'SAVINGS'],
  ['left', null],
];

@Component({
  selector: 'app-summary-page',
  imports: [FinanceIcon, NgTemplateOutlet, PeriodPicker, TranslocoDirective],
  templateUrl: './summary-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SummaryPage {
  private readonly operationFiltersService = inject(OperationFiltersService);
  protected readonly summaryService = inject(SummaryService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly moneyService = inject(MoneyService);
  private readonly router = inject(Router);

  protected readonly purposes = PURPOSES;
  protected readonly stats = computed<SummaryStat[]>(() => {
    const sums = this.summaryService.sums();
    const previousSums = this.summaryService.previousSums();
    return SHELVES.map(([key, shelf]) => ({
      key,
      shelf,
      amount: sums[key],
      previous: previousSums && previousSums[key],
    }));
  });

  protected open(shelf: OperationShelf, filters: Partial<OperationFilters> = {}): void {
    this.operationFiltersService.clearEverything();
    this.operationFiltersService.shelf.set(shelf);
    this.operationFiltersService.change(filters);
    void this.router.navigateByUrl('/');
  }

  protected cover({ account, pools }: AccountPools, purpose: ExpensePurpose): void {
    const amount = Math.min(-pools[purpose], pools.UNKNOWN);
    this.financeDialogService.assign({ accountId: account.id, purpose, amount });
  }
}
