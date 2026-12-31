import { Injectable, inject } from '@angular/core';
import { ConfirmService } from '@home-app/shell';
import { TripsService } from '../data/trips.service';

@Injectable({ providedIn: 'root' })
export class UnsavedChangesService {
  private readonly confirmService = inject(ConfirmService);
  private readonly tripsService = inject(TripsService);

  leave(changed: boolean, onLeave: () => void): void {
    if (this.tripsService.saving()) {
      return;
    }
    if (!changed) {
      onLeave();
      return;
    }
    this.ask(onLeave, () => undefined);
  }

  mayLeave(changed: boolean): Promise<boolean> {
    if (this.tripsService.saving()) {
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
      titleKey: 'trips.discard.title',
      textKey: 'trips.discard.text',
      cancelKey: 'trips.discard.back',
      confirmKey: 'trips.discard.ok',
      danger: true,
      onConfirm: onLeave,
      onCancel: onStay,
    });
  }
}
