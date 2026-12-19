import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, concat, defer, filter, forkJoin, ignoreElements, map, tap } from 'rxjs';
import { OrganizerLoading } from '../data/organizer.service';
import { WarrantyService } from '../warranty/warranty.service';
import { EquipmentApiService } from './equipment-api.service';
import {
  DraftManualFile,
  DraftPhoto,
  Equipment,
  EquipmentChange,
  EquipmentEntry,
  ManualFile,
  TrashedEquipment,
} from './equipment-models';

interface EquipmentContents {
  readonly equipment: readonly Equipment[];
  readonly trash: readonly TrashedEquipment[];
}

@Injectable({ providedIn: 'root' })
export class EquipmentService {
  private readonly equipmentApiService = inject(EquipmentApiService);
  private readonly warrantyService = inject(WarrantyService);

  private readonly currentLoading = signal<OrganizerLoading>('LOADING');
  private readonly contents = signal<EquipmentContents>({ equipment: [], trash: [] });
  private newestRead = 0;

  readonly loading = this.currentLoading.asReadonly();
  readonly equipment = computed(() => this.contents().equipment);
  readonly trash = computed(() => this.contents().trash);

  load(): void {
    this.currentLoading.set('LOADING');
    this.reload();
  }

  reload(): void {
    this.readContents().subscribe({
      complete: () => this.currentLoading.set('READY'),
      error: () =>
        this.currentLoading.update((loading) => (loading === 'READY' ? 'READY' : 'FAILED')),
    });
  }

  equipmentOf(id: string | null): Equipment | undefined {
    return this.equipment().find((equipment) => equipment.id === id);
  }

  save({ plan, photo, manualFile, warrantyIds }: EquipmentChange): Observable<void> {
    return defer(() => {
      const saving = concat(
        this.equipmentApiService.save(plan),
        ...this.photoChange(plan.id, photo),
        ...this.manualChange(plan.id, manualFile),
        ...this.warrantyChange(plan.id, warrantyIds),
      );
      return concat(this.changing(saving), this.warrantyService.refresh()).pipe(
        tap({ error: () => this.reload() }),
      );
    });
  }

  addManual(id: string, file: ManualFile): Observable<void> {
    return this.changing(this.equipmentApiService.addManual(id, file));
  }

  downloadManual(id: string): Observable<void> {
    return this.changing(this.equipmentApiService.downloadManual(id));
  }

  manualUrl(id: string): string {
    return this.equipmentApiService.manualUrl(id);
  }

  saveEntry(id: string, entry: EquipmentEntry): Observable<void> {
    return this.changing(this.equipmentApiService.saveEntry(id, entry));
  }

  removeEntry(id: string, entryId: string): Observable<void> {
    return this.changing(this.equipmentApiService.removeEntry(id, entryId));
  }

  moveToTrash(id: string): Observable<void> {
    return this.changing(this.equipmentApiService.moveToTrash(id));
  }

  restoreFromTrash(id: string): Observable<void> {
    return this.changing(this.equipmentApiService.restoreFromTrash(id));
  }

  emptyTrash(): Observable<void> {
    return this.changing(this.equipmentApiService.emptyTrash());
  }

  private photoChange(id: string, photo: DraftPhoto | null): readonly Observable<unknown>[] {
    const stored = this.equipmentOf(id)?.photo;
    if (photo?.content && photo.id !== stored?.id) {
      const { content } = photo;
      return [this.equipmentApiService.addPhoto(id, { id: photo.id, content })];
    }
    return stored && !photo ? [this.equipmentApiService.removePhoto(id, stored.id)] : [];
  }

  private manualChange(id: string, file: DraftManualFile | null): readonly Observable<unknown>[] {
    if (file?.content) {
      const { name, content } = file;
      return [this.equipmentApiService.addManual(id, { name, content })];
    }
    const stored = this.equipmentOf(id)?.manual.fileName;
    return stored && !file ? [this.equipmentApiService.removeManual(id)] : [];
  }

  private warrantyChange(id: string, pinned: readonly string[]): readonly Observable<unknown>[] {
    const stored = this.warrantyService
      .warranties()
      .filter(({ equipmentId }) => equipmentId === id)
      .map((warranty) => warranty.id);
    const same =
      stored.length === pinned.length && stored.every((warrantyId) => pinned.includes(warrantyId));
    return same ? [] : [this.equipmentApiService.pinWarranties(id, pinned)];
  }

  private changing(change: Observable<unknown>): Observable<void> {
    return concat(change.pipe(ignoreElements()), this.readContents());
  }

  private readContents(): Observable<void> {
    return defer(() => {
      this.newestRead += 1;
      const read = this.newestRead;
      return forkJoin({
        equipment: this.equipmentApiService.equipment(),
        trash: this.equipmentApiService.trash(),
      }).pipe(
        filter(() => read === this.newestRead),
        tap((contents) => this.contents.set(contents)),
        map(() => undefined),
      );
    });
  }
}
