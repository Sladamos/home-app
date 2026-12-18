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
    this.confirmService.ask({
      titleKey: 'organizer.discard.title',
      textKey: 'organizer.discard.text',
      cancelKey: 'organizer.discard.back',
      confirmKey: 'organizer.discard.ok',
      danger: true,
      onConfirm: onLeave,
    });
  }
}
