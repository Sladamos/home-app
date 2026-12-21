import { Injectable, inject } from '@angular/core';
import { ConfirmService } from '@home-app/shell';
import { FlatSavingService } from './flat-saving.service';

@Injectable({ providedIn: 'root' })
export class UnsavedChangesService {
  private readonly confirmService = inject(ConfirmService);
  private readonly flatSavingService = inject(FlatSavingService);

  leave(changed: boolean, onLeave: () => void): void {
    if (this.flatSavingService.saving()) {
      return;
    }
    if (!changed) {
      onLeave();
      return;
    }
    this.ask(onLeave, () => undefined);
  }

  mayLeave(changed: boolean): Promise<boolean> {
    if (this.flatSavingService.saving()) {
      return Promise.resolve(false);
    }
    return changed
      ? new Promise((resolve) =>
          this.ask(
            () => resolve(true),
            () => resolve(false),
          ),
        )
      : Promise.resolve(true);
  }

  private ask(onLeave: () => void, onStay: () => void): void {
    this.confirmService.ask({
      titleKey: 'flat.discard.title',
      textKey: 'flat.discard.text',
      cancelKey: 'flat.discard.back',
      confirmKey: 'flat.discard.ok',
      danger: true,
      onConfirm: onLeave,
      onCancel: onStay,
    });
  }
}
