import { Injectable, inject, signal } from '@angular/core';
import { Observable, forkJoin, switchMap, tap } from 'rxjs';
import { SportApiService } from '../data/sport-api.service';
import { InTrash, Weight, WeightPlan } from '../data/sport-models';

@Injectable({ providedIn: 'root' })
export class WeightService {
  private readonly sportApiService = inject(SportApiService);
  private readonly active = signal<readonly Weight[]>([]);
  private readonly inTrash = signal<readonly InTrash<Weight>[]>([]);

  readonly weights = this.active.asReadonly();
  readonly trash = this.inTrash.asReadonly();

  refresh(): Observable<unknown> {
    const lists = forkJoin([this.sportApiService.weights(), this.sportApiService.weightTrash()]);
    return lists.pipe(
      tap(([weights, trash]) => {
        this.active.set(weights);
        this.inTrash.set(trash);
      }),
    );
  }

  weightOf(id: string | null): Weight | undefined {
    return this.weights().find((weight) => weight.id === id);
  }

  add(id: string, plan: WeightPlan): Observable<unknown> {
    const added = this.sportApiService.addWeight(id, plan);
    return added.pipe(switchMap(() => this.refresh()));
  }

  change(id: string, plan: WeightPlan): Observable<unknown> {
    const changed = this.sportApiService.changeWeight(id, plan);
    return changed.pipe(switchMap(() => this.refresh()));
  }

  moveToTrash(id: string): Observable<unknown> {
    const moved = this.sportApiService.moveToTrash('weight', id);
    return moved.pipe(switchMap(() => this.refresh()));
  }

  restore(id: string): Observable<unknown> {
    const restored = this.sportApiService.restore('weight', id);
    return restored.pipe(switchMap(() => this.refresh()));
  }

  emptyTrash(): Observable<unknown> {
    const emptied = this.sportApiService.emptyTrash('weight');
    return emptied.pipe(switchMap(() => this.refresh()));
  }
}
