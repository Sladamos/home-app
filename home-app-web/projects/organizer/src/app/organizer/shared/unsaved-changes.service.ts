import { Injectable, inject } from '@angular/core';
import { ConfirmService } from '@home-app/shell';
import { OrganizerSavingService } from './organizer-saving.service';

@Injectable({ providedIn: 'root' })
export class UnsavedChangesService {
  private readonly confirmService = inject(ConfirmService);
  private readonly organizerSavingService = inject(OrganizerSavingService);

  leave(changed: boolean, onLeave: () => void): void {
    if (this.organizerSavingService.saving()) {
      return;
    }
    if (!changed) {
      onLeave();
      return;
    }
    this.ask(onLeave, () => undefined);
  }

  mayLeave(changed: boolean): Promise<boolean> {
    if (this.organizerSavingService.saving()) {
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
      titleKey: 'organizer.discard.title',
      textKey: 'organizer.discard.text',
      cancelKey: 'organizer.discard.back',
      confirmKey: 'organizer.discard.ok',
      danger: true,
      onConfirm: onLeave,
      onCancel: onStay,
    });
  }
}
