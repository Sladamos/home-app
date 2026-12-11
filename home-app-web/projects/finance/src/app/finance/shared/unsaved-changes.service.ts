import { Injectable, inject } from '@angular/core';
import { ConfirmService } from '@home-app/shell';
import { FinanceSavingService } from './finance-saving.service';

@Injectable({ providedIn: 'root' })
export class UnsavedChangesService {
  private readonly confirmService = inject(ConfirmService);
  private readonly financeSavingService = inject(FinanceSavingService);

  leave(changed: boolean, onLeave: () => void): void {
    if (this.financeSavingService.saving()) {
      return;
    }
    if (!changed) {
      onLeave();
      return;
    }
    this.confirmService.ask({
      titleKey: 'finance.discard.title',
      textKey: 'finance.discard.text',
      cancelKey: 'finance.discard.back',
      confirmKey: 'finance.discard.ok',
      danger: true,
      onConfirm: onLeave,
    });
  }
}
