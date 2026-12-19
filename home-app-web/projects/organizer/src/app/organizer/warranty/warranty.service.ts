import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, concat, defer, filter, forkJoin, ignoreElements, map, tap } from 'rxjs';
import { OrganizerLoading } from '../data/organizer.service';
import { WarrantyApiService } from './warranty-api.service';
import { DraftProof, TrashedWarranty, Warranty, WarrantyPlan } from './warranty-models';

interface WarrantyContents {
  readonly warranties: readonly Warranty[];
  readonly trash: readonly TrashedWarranty[];
}

@Injectable({ providedIn: 'root' })
export class WarrantyService {
  private readonly warrantyApiService = inject(WarrantyApiService);

  private readonly currentLoading = signal<OrganizerLoading>('LOADING');
  private readonly contents = signal<WarrantyContents>({ warranties: [], trash: [] });
  private newestRead = 0;

  readonly loading = this.currentLoading.asReadonly();
  readonly warranties = computed(() => this.contents().warranties);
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

  warrantyOf(id: string | null): Warranty | undefined {
    return this.warranties().find((warranty) => warranty.id === id);
  }

  save(plan: WarrantyPlan, proofs: readonly DraftProof[]): Observable<void> {
    return defer(() => {
      const stored = this.warrantyOf(plan.id)?.proofs.map(({ id }) => id) ?? [];
      const kept = proofs.map(({ id }) => id);
      const adding = proofs.flatMap(({ id, name, content }) =>
        content && !stored.includes(id)
          ? [this.warrantyApiService.addProof({ warrantyId: plan.id, id, name, content })]
          : [],
      );
      const removing = stored
        .filter((id) => !kept.includes(id))
        .map((id) => this.warrantyApiService.removeProof(plan.id, id));
      const saving = concat(this.warrantyApiService.save(plan), ...adding, ...removing);
      return this.changing(saving).pipe(tap({ error: () => this.reload() }));
    });
  }

  refresh(): Observable<void> {
    return this.readContents();
  }

  moveToTrash(id: string): Observable<void> {
    return this.changing(this.warrantyApiService.moveToTrash(id));
  }

  restoreFromTrash(id: string): Observable<void> {
    return this.changing(this.warrantyApiService.restoreFromTrash(id));
  }

  emptyTrash(): Observable<void> {
    return this.changing(this.warrantyApiService.emptyTrash());
  }

  private changing(change: Observable<unknown>): Observable<void> {
    return concat(change.pipe(ignoreElements()), this.readContents());
  }

  private readContents(): Observable<void> {
    return defer(() => {
      this.newestRead += 1;
      const read = this.newestRead;
      return forkJoin({
        warranties: this.warrantyApiService.warranties(),
        trash: this.warrantyApiService.trash(),
      }).pipe(
        filter(() => read === this.newestRead),
        tap((contents) => this.contents.set(contents)),
        map(() => undefined),
      );
    });
  }
}
