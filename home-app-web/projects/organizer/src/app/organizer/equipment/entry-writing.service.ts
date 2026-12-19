import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { TodayService } from '../dates/today.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { EquipmentEntry, EquipmentEntryContent } from './equipment-models';
import { EquipmentService } from './equipment.service';

@Injectable({ providedIn: 'root' })
export class EntryWritingService {
  private readonly equipmentService = inject(EquipmentService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly todayService = inject(TodayService);
  private readonly toastService = inject(ToastService);

  private equipmentId = '';
  private readonly stored = signal<EquipmentEntry | null>(null);
  private readonly current = signal<EquipmentEntry>(this.empty());

  readonly written = this.current.asReadonly();
  readonly edited = computed(() => this.stored() !== null);
  readonly changed = computed(() => {
    const { day, text } = this.current();
    const stored = this.stored();
    return stored ? text.trim() !== stored.text || day !== stored.day : !!text.trim();
  });

  start(equipmentId: string): void {
    this.equipmentId = equipmentId;
    this.startOver();
  }

  edit(entry: EquipmentEntry): void {
    this.leave(() => {
      this.stored.set(entry);
      this.current.set(entry);
    });
  }

  cancel(): void {
    this.leave(() => undefined);
  }

  change(change: Partial<EquipmentEntryContent>): void {
    this.current.update((entry) => ({ ...entry, ...change }));
  }

  save(): void {
    const { id, day, text } = this.current();
    const entry = { id, day, text: text.trim() };
    if (!entry.text) {
      return;
    }
    if (!this.changed()) {
      this.startOver();
      return;
    }
    const messageKey = this.edited() ? 'organizer.toast.saved' : 'organizer.entry.added';
    const saving = this.equipmentService.saveEntry(this.equipmentId, entry);
    this.organizerSavingService.save(saving, () => {
      this.startOver();
      this.toastService.show({ messageKey });
    });
  }

  remove(entry: EquipmentEntry): void {
    const { equipmentId } = this;
    const removing = this.equipmentService.removeEntry(equipmentId, entry.id);
    this.organizerSavingService.save(removing, () => {
      const undo = () => this.restore(equipmentId, entry);
      this.toastService.show({ messageKey: 'organizer.entry.removed', undo });
    });
  }

  leave(onLeft: () => void): void {
    this.unsavedChangesService.leave(this.changed(), () => {
      this.startOver();
      onLeft();
    });
  }

  private restore(equipmentId: string, entry: EquipmentEntry): void {
    const restoring = this.equipmentService.saveEntry(equipmentId, entry);
    this.organizerSavingService.save(restoring, () =>
      this.toastService.show({ messageKey: 'organizer.entry.restored' }),
    );
  }

  private startOver(): void {
    this.stored.set(null);
    this.current.set(this.empty());
  }

  private empty(): EquipmentEntry {
    return { id: crypto.randomUUID(), day: this.todayService.today(), text: '' };
  }
}
