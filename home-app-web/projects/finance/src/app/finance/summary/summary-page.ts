import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { OperationFiltersService, OperationShelf } from '../operations/operation-filters.service';
import { PeriodPicker } from '../period/period-picker';
import { MoneyService } from '../shared/money.service';

@Component({
  selector: 'app-summary-page',
  imports: [PeriodPicker, TranslocoDirective],
  templateUrl: './summary-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SummaryPage {
  protected readonly operationFiltersService = inject(OperationFiltersService);
  protected readonly moneyService = inject(MoneyService);
  private readonly router = inject(Router);

  protected openShelf(shelf: OperationShelf): void {
    this.operationFiltersService.clearEverything();
    this.operationFiltersService.shelf.set(shelf);
    void this.router.navigateByUrl('/');
  }
}
