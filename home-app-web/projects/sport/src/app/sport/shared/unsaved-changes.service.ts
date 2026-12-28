import { Injectable, inject } from '@angular/core';
import { ConfirmService } from '@home-app/shell';
import { SportSavingService } from './sport-saving.service';

@Injectable({ providedIn: 'root' })
export class UnsavedChangesService {
  private readonly confirmService = inject(ConfirmService);
  private readonly sportSavingService = inject(SportSavingService);

  leave(changed: boolean, onLeave: () => void): void {
    if (this.sportSavingService.saving()) {
      return;
    }
    if (!changed) {
      onLeave();
      return;
    }
    this.ask(onLeave, () => undefined);
  }

  mayLeave(changed: boolean): Promise<boolean> {
    if (this.sportSavingService.saving()) {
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
      titleKey: 'sport.discard.title',
      textKey: 'sport.discard.text',
      cancelKey: 'sport.discard.back',
      confirmKey: 'sport.discard.ok',
      danger: true,
      onConfirm: onLeave,
      onCancel: onStay,
    });
  }
}
