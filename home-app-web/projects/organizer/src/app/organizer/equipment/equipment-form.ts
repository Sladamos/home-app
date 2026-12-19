import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
  viewChild,
} from '@angular/core';
import { AppIcon, DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { ManualFileService } from '../manual/manual-file.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import {
  EquipmentDraft,
  EquipmentDraftErrors,
  EquipmentDraftService,
} from './equipment-draft.service';
import { EquipmentService } from './equipment.service';
import { ManualFileField } from './manual-file-field';
import { PhotoField } from './photo-field';
import { PinnedWarrantiesField } from './pinned-warranties-field';
import { ShownEquipmentService } from './shown-equipment.service';

type TextField = 'name' | 'model' | 'serialNumber' | 'description' | 'manualLink';

@Component({
  selector: 'app-equipment-form',
  imports: [
    A11yModule,
    AppIcon,
    DateField,
    ManualFileField,
    OrganizerModal,
    PhotoField,
    PinnedWarrantiesField,
    TranslocoDirective,
  ],
  templateUrl: './equipment-form.html',
  host: {
    '(document:dragover)': '$event.preventDefault()',
    '(document:drop)': '$event.preventDefault()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EquipmentForm implements OnInit {
  private readonly equipmentService = inject(EquipmentService);
  private readonly shownEquipmentService = inject(ShownEquipmentService);
  private readonly equipmentDraftService = inject(EquipmentDraftService);
  private readonly manualFileService = inject(ManualFileService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);

  readonly equipmentId = input<string | null>(null);
  private readonly newEquipmentId = crypto.randomUUID();
  private readonly photoField = viewChild.required(PhotoField);
  private readonly manualFileField = viewChild.required(ManualFileField);

  protected readonly draft = signal<EquipmentDraft>(this.equipmentDraftService.empty());
  private readonly saved = signal<EquipmentDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<EquipmentDraftErrors>(() =>
    this.submitted() ? this.equipmentDraftService.errorsOf(this.draft()) : {},
  );

  ngOnInit(): void {
    const equipment = this.equipmentService.equipmentOf(this.equipmentId());
    if (equipment) {
      const warranties = this.shownEquipmentService.warrantiesOf(equipment.id);
      const warrantyIds = warranties.map(({ id }) => id);
      const draft = this.equipmentDraftService.draftOf(equipment, warrantyIds);
      this.draft.set(draft);
      this.saved.set(draft);
    }
  }

  protected change(change: Partial<EquipmentDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeText(field: TextField, event: Event): void {
    const { value } = event.target as HTMLInputElement | HTMLTextAreaElement;
    this.change({ [field]: value });
  }

  protected drop(event: DragEvent): void {
    const file = event.dataTransfer?.files[0];
    if (!file) {
      return;
    }
    if (this.manualFileService.isPdf(file)) {
      this.manualFileField().add(file);
      return;
    }
    void this.photoField().add(file);
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const equipmentId = this.equipmentId();
    const id = equipmentId ?? this.newEquipmentId;
    const change = this.equipmentDraftService.changeOf(id, this.draft());
    const saving = this.equipmentService.save(change);
    this.organizerSavingService.save(saving, () => {
      this.organizerDialogService.openEquipment(id);
      const params = { name: change.plan.name };
      const messageKey = equipmentId ? 'organizer.toast.saved' : 'organizer.warranty.added';
      this.toastService.show({ messageKey, params });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.close());
  }

  private close(): void {
    const equipmentId = this.equipmentId();
    if (equipmentId) {
      this.organizerDialogService.openEquipment(equipmentId);
      return;
    }
    this.organizerDialogService.close();
  }
}
