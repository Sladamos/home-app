import { Injectable, inject } from '@angular/core';
import { ConfirmService, ToastService } from '@home-app/shell';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { Warranty } from './warranty-models';
import { WarrantyService } from './warranty.service';

@Injectable({ providedIn: 'root' })
export class WarrantyActionService {
  private readonly warrantyService = inject(WarrantyService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);

  askToRemove(warranty: Warranty): void {
    this.confirmService.ask({
      titleKey: 'organizer.warranty.removal.title',
      textKey: warranty.proofs.length
        ? 'organizer.warranty.removal.textWithProofs'
        : 'organizer.removal.text',
      params: { title: warranty.name },
      cancelKey: 'app.cancel',
      confirmKey: 'organizer.removal.ok',
      danger: true,
      onConfirm: () => this.remove(warranty),
    });
  }

  restore(id: string, title: string): void {
    const restoring = this.warrantyService.restoreFromTrash(id);
    this.organizerSavingService.save(restoring, () =>
      this.toastService.show({ messageKey: 'organizer.toast.restored', params: { title } }),
    );
  }

  private remove({ id, name }: Warranty): void {
    const removing = this.warrantyService.moveToTrash(id);
    this.organizerSavingService.save(removing, () => {
      this.organizerDialogService.close();
      const undo = () => this.restore(id, name);
      const params = { title: name };
      this.toastService.show({ messageKey: 'organizer.toast.trashed', params, undo });
    });
  }
}
