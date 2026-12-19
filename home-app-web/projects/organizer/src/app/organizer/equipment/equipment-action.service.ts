import { Injectable, inject } from '@angular/core';
import { ConfirmService, ToastService } from '@home-app/shell';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { Equipment } from './equipment-models';
import { EquipmentService } from './equipment.service';
import { ShownEquipmentService } from './shown-equipment.service';

@Injectable({ providedIn: 'root' })
export class EquipmentActionService {
  private readonly equipmentService = inject(EquipmentService);
  private readonly shownEquipmentService = inject(ShownEquipmentService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);

  askToRemove(equipment: Equipment): void {
    const warranties = this.shownEquipmentService.warrantiesOf(equipment.id);
    this.confirmService.ask({
      titleKey: 'organizer.equipment.removal.title',
      textKey: this.removalText(equipment, warranties.length > 0),
      params: { title: equipment.name },
      cancelKey: 'app.cancel',
      confirmKey: 'organizer.removal.ok',
      danger: true,
      onConfirm: () => this.remove(equipment),
    });
  }

  restore(id: string, title: string): void {
    const restoring = this.equipmentService.restoreFromTrash(id);
    this.organizerSavingService.save(restoring, () =>
      this.toastService.show({ messageKey: 'organizer.toast.restored', params: { title } }),
    );
  }

  private removalText({ entries }: Equipment, withWarranties: boolean): string {
    if (withWarranties) {
      return entries.length
        ? 'organizer.equipment.removal.textWithEntriesAndWarranties'
        : 'organizer.equipment.removal.textWithWarranties';
    }
    return entries.length
      ? 'organizer.equipment.removal.textWithEntries'
      : 'organizer.removal.text';
  }

  private remove({ id, name }: Equipment): void {
    const removing = this.equipmentService.moveToTrash(id);
    this.organizerSavingService.save(removing, () => {
      this.organizerDialogService.close();
      const undo = () => this.restore(id, name);
      const params = { title: name };
      this.toastService.show({ messageKey: 'organizer.toast.trashed', params, undo });
    });
  }
}
