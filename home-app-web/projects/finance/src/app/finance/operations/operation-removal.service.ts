import { Injectable, inject } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { OperationTextService } from './operation-text.service';

@Injectable({ providedIn: 'root' })
export class OperationRemovalService {
  private readonly financeService = inject(FinanceService);
  private readonly financeSavingService = inject(FinanceSavingService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly operationTextService = inject(OperationTextService);
  private readonly toastService = inject(ToastService);

  remove(removed: Operation): void {
    const title = this.operationTextService.titleOf(removed);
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
