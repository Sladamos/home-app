import { Injectable, inject, signal } from '@angular/core';
import { Observable, forkJoin, switchMap, tap } from 'rxjs';
import { SportApiService } from '../data/sport-api.service';
import { InTrash, BloodPressure, BloodPressurePlan } from '../data/sport-models';

@Injectable({ providedIn: 'root' })
export class BloodPressureService {
  private readonly sportApiService = inject(SportApiService);
  private readonly active = signal<readonly BloodPressure[]>([]);
  private readonly inTrash = signal<readonly InTrash<BloodPressure>[]>([]);

  readonly bloodPressures = this.active.asReadonly();
  readonly trash = this.inTrash.asReadonly();

  refresh(): Observable<unknown> {
    const lists = forkJoin([
      this.sportApiService.bloodPressures(),
      this.sportApiService.bloodPressureTrash(),
    ]);
    return lists.pipe(
      tap(([bloodPressures, trash]) => {
        this.active.set(bloodPressures);
        this.inTrash.set(trash);
      }),
    );
  }

  bloodPressureOf(id: string | null): BloodPressure | undefined {
    return this.bloodPressures().find((bloodPressure) => bloodPressure.id === id);
  }

  add(id: string, plan: BloodPressurePlan): Observable<unknown> {
    const added = this.sportApiService.addBloodPressure(id, plan);
    return added.pipe(switchMap(() => this.refresh()));
  }

  change(id: string, plan: BloodPressurePlan): Observable<unknown> {
    const changed = this.sportApiService.changeBloodPressure(id, plan);
    return changed.pipe(switchMap(() => this.refresh()));
  }

  moveToTrash(id: string): Observable<unknown> {
    const moved = this.sportApiService.moveToTrash('bloodPressure', id);
    return moved.pipe(switchMap(() => this.refresh()));
  }

  restore(id: string): Observable<unknown> {
    const restored = this.sportApiService.restore('bloodPressure', id);
    return restored.pipe(switchMap(() => this.refresh()));
  }

  emptyTrash(): Observable<unknown> {
    const emptied = this.sportApiService.emptyTrash('bloodPressure');
    return emptied.pipe(switchMap(() => this.refresh()));
  }
}
