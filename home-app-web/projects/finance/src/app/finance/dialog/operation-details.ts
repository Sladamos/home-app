import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { AppIcon, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { FinanceDialogService } from './finance-dialog.service';

@Component({
  selector: 'app-operation-details',
  imports: [AppIcon, FinanceIcon, FinanceModal, TranslocoDirective],
  templateUrl: './operation-details.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OperationDetails {
  protected readonly financeService = inject(FinanceService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly moneyService = inject(MoneyService);
  protected readonly localFormatService = inject(LocalFormatService);
  private readonly toastService = inject(ToastService);
  private readonly financeSavingService = inject(FinanceSavingService);

  readonly operationId = input.required<string>();
  protected readonly operation = computed(() =>
    this.financeService.operationOf(this.operationId()),
  );
  protected readonly from = computed(() =>
    this.financeService.accountOf(this.operation()?.fromId ?? null),
  );
  protected readonly to = computed(() =>
    this.financeService.accountOf(this.operation()?.toId ?? null),
  );
  protected readonly heading = computed(
    () => this.operation()?.title || `${this.from()?.name} → ${this.to()?.name}`,
  );

  protected remove(): void {
    const removed = this.operation();
    if (!removed) {
      return;
    }
    const title = this.heading();
    const removing = this.financeService.removeOperation(removed.id);
    this.financeSavingService.save(removing, () => {
      this.financeDialogService.close();
      this.toastService.show({
        messageKey: 'finance.toast.removed',
        params: { title },
        undo: () => this.bringBack(removed),
      });
    });
  }

  private bringBack(removed: Operation): void {
    const saving = this.financeService.saveOperation(removed);
    this.financeSavingService.save(saving, () => undefined);
  }
}
