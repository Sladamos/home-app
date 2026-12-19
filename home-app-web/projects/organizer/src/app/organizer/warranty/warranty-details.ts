import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { EquipmentService } from '../equipment/equipment.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { ProofViewer } from './proof-viewer';
import { ShownWarrantyService } from './shown-warranty.service';
import { WarrantyActionService } from './warranty-action.service';
import { WarrantyProof } from './warranty-models';
import { WarrantyTextService } from './warranty-text.service';
import { WarrantyService } from './warranty.service';

@Component({
  selector: 'app-warranty-details',
  imports: [AppIcon, OrganizerModal, ProofViewer, TranslocoDirective],
  templateUrl: './warranty-details.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WarrantyDetails {
  private readonly warrantyService = inject(WarrantyService);
  private readonly equipmentService = inject(EquipmentService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly shownWarrantyService = inject(ShownWarrantyService);
  protected readonly warrantyActionService = inject(WarrantyActionService);
  protected readonly warrantyTextService = inject(WarrantyTextService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly warrantyId = input.required<string>();
  protected readonly warranty = computed(() => this.warrantyService.warrantyOf(this.warrantyId()));
  protected readonly equipment = computed(() =>
    this.equipmentService.equipmentOf(this.warranty()?.equipmentId ?? ''),
  );
  protected readonly photos = computed(
    () =>
      this.warranty()?.proofs.filter(
        ({ id, kind }) => kind === 'JPEG' && !this.missing().includes(id),
      ) ?? [],
  );
  protected readonly missing = signal<readonly string[]>([]);
  protected readonly viewed = signal<WarrantyProof | null>(null);

  protected markMissing({ id }: WarrantyProof): void {
    this.missing.update((missing) => [...missing, id]);
  }
}
