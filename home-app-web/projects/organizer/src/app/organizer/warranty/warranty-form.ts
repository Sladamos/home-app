import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { AppIcon, DateField, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { IntervalField } from '../dialog/interval-field';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { EquipmentService } from '../equipment/equipment.service';
import { PERIOD_UNITS } from '../data/organizer-models';
import { OrganizerModal } from '../shared/organizer-modal';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { ProofsField } from './proofs-field';
import { ShownWarrantyService } from './shown-warranty.service';
import {
  WARRANTY_PERIODS,
  WARRANTY_REMINDERS,
  WarrantyDraft,
  WarrantyDraftErrors,
  WarrantyDraftService,
  WarrantyPeriod,
  WarrantyStart,
} from './warranty-draft.service';
import { WarrantyService } from './warranty.service';

@Component({
  selector: 'app-warranty-form',
  imports: [
    A11yModule,
    AppIcon,
    DateField,
    IntervalField,
    OrganizerModal,
    ProofsField,
    TranslocoDirective,
  ],
  templateUrl: './warranty-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WarrantyForm implements OnInit {
  private readonly warrantyService = inject(WarrantyService);
  private readonly equipmentService = inject(EquipmentService);
  private readonly warrantyDraftService = inject(WarrantyDraftService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly shownWarrantyService = inject(ShownWarrantyService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly warrantyId = input<string | null>(null);
  readonly start = input<WarrantyStart | null>(null);
  private readonly newWarrantyId = crypto.randomUUID();

  protected readonly periods = WARRANTY_PERIODS;
  protected readonly reminders = WARRANTY_REMINDERS;
  protected readonly periodUnits = PERIOD_UNITS;
  protected readonly equipment = computed(() =>
    [...this.equipmentService.equipment()].sort((first, second) =>
      first.name.localeCompare(second.name, 'pl'),
    ),
  );
  protected readonly draft = signal<WarrantyDraft>(this.warrantyDraftService.empty());
  private readonly saved = signal<WarrantyDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<WarrantyDraftErrors>(() =>
    this.submitted() ? this.warrantyDraftService.errorsOf(this.draft()) : {},
  );
  protected readonly validUntil = computed(() =>
    this.warrantyDraftService.validUntilOf(this.draft()),
  );

  ngOnInit(): void {
    const warranty = this.warrantyService.warrantyOf(this.warrantyId());
    const start = this.start();
    if (warranty) {
      this.begin(this.warrantyDraftService.draftOf(warranty));
    } else if (start) {
      this.begin(this.warrantyDraftService.draftFrom(start));
    }
  }

  protected change(change: Partial<WarrantyDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeText(field: 'name' | 'shop' | 'description', event: Event): void {
    const { value } = event.target as HTMLInputElement | HTMLTextAreaElement;
    this.change({ [field]: value });
  }

  protected changePurchaseDay(day: string): void {
    this.draft.update((draft) => this.warrantyDraftService.withPurchaseDay(draft, day));
  }

  protected changePeriod(period: WarrantyPeriod): void {
    this.draft.update((draft) => this.warrantyDraftService.withPeriod(draft, period));
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const start = this.warrantyDraftService.startOf(this.draft());
    const warrantyId = this.warrantyId();
    const plan = { ...start, id: warrantyId ?? this.newWarrantyId };
    const saving = this.warrantyService.save(plan, this.draft().proofs);
    this.organizerSavingService.save(saving, () => {
      this.close();
      const params = { name: plan.name };
      const messageKey = warrantyId ? 'organizer.toast.saved' : 'organizer.warranty.added';
      this.toastService.show({ messageKey, params });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.close());
  }

  private close(): void {
    const warrantyId = this.warrantyId();
    if (warrantyId) {
      this.organizerDialogService.openWarranty(warrantyId);
      return;
    }
    const start = this.start();
    if (start) {
      this.organizerDialogService.openEquipment(start.equipmentId);
      return;
    }
    this.organizerDialogService.close();
  }

  private begin(draft: WarrantyDraft): void {
    this.draft.set(draft);
    this.saved.set(draft);
  }
}
