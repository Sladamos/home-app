import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { ManualReader } from '../manual/manual-reader';
import { ManualTextService } from '../manual/manual-text.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { ProofViewer } from '../warranty/proof-viewer';
import { WarrantyProof } from '../warranty/warranty-models';
import { WarrantyRow } from '../warranty/warranty-row';
import { EntryWritingService } from './entry-writing.service';
import { EquipmentActionService } from './equipment-action.service';
import { EquipmentEntries } from './equipment-entries';
import { Equipment } from './equipment-models';
import { EquipmentPhotoView } from './equipment-photo';
import { EquipmentService } from './equipment.service';
import { ShownEquipmentService } from './shown-equipment.service';

const MAX_WARRANTY_NAME_LENGTH = 200;

@Component({
  selector: 'app-equipment-details',
  imports: [
    AppIcon,
    EquipmentEntries,
    EquipmentPhotoView,
    ManualReader,
    OrganizerModal,
    ProofViewer,
    TranslocoDirective,
    WarrantyRow,
  ],
  templateUrl: './equipment-details.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EquipmentDetails implements OnInit {
  private readonly equipmentService = inject(EquipmentService);
  private readonly shownEquipmentService = inject(ShownEquipmentService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly equipmentActionService = inject(EquipmentActionService);
  protected readonly entryWritingService = inject(EntryWritingService);
  protected readonly manualTextService = inject(ManualTextService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly equipmentId = input.required<string>();
  protected readonly equipment = computed(() =>
    this.equipmentService.equipmentOf(this.equipmentId()),
  );
  protected readonly hasFacts = computed(() => {
    const equipment = this.equipment();
    const { model, serialNumber, boughtOn, description } = equipment ?? {};
    return !!(model || serialNumber || boughtOn || description);
  });
  protected readonly warranties = computed(() =>
    this.shownEquipmentService.warrantiesOf(this.equipmentId()),
  );
  protected readonly photos = computed<readonly WarrantyProof[]>(() => {
    const equipment = this.equipment();
    return equipment?.photo ? [{ ...equipment.photo, name: equipment.name, kind: 'JPEG' }] : [];
  });
  protected readonly enlarged = signal(false);
  protected readonly reading = signal(false);

  ngOnInit(): void {
    this.entryWritingService.start(this.equipmentId());
  }

  protected leave(): void {
    this.entryWritingService.leave(() => this.organizerDialogService.close());
  }

  protected edit(): void {
    this.entryWritingService.leave(() =>
      this.organizerDialogService.editEquipment(this.equipmentId()),
    );
  }

  protected openWarranty(id: string): void {
    this.entryWritingService.leave(() => this.organizerDialogService.openWarranty(id));
  }

  protected addWarranty({ id, name, model, boughtOn }: Equipment): void {
    const fullName = [name, model].filter(Boolean).join(' ').slice(0, MAX_WARRANTY_NAME_LENGTH);
    const start = { name: fullName.trim(), boughtOn, equipmentId: id };
    this.entryWritingService.leave(() => this.organizerDialogService.addWarranty(start));
  }
}
