import { Injectable, inject, signal } from '@angular/core';
import { Observable, forkJoin, switchMap, tap } from 'rxjs';
import { SportApiService } from '../data/sport-api.service';
import { InTrash, Swim, SwimPlan } from '../data/sport-models';

@Injectable({ providedIn: 'root' })
export class SwimService {
  private readonly sportApiService = inject(SportApiService);
  private readonly active = signal<readonly Swim[]>([]);
  private readonly inTrash = signal<readonly InTrash<Swim>[]>([]);

  readonly swims = this.active.asReadonly();
  readonly trash = this.inTrash.asReadonly();

  refresh(): Observable<unknown> {
    const lists = forkJoin([this.sportApiService.swims(), this.sportApiService.swimTrash()]);
    return lists.pipe(
      tap(([swims, trash]) => {
        this.active.set(swims);
        this.inTrash.set(trash);
      }),
    );
  }

  swimOf(id: string | null): Swim | undefined {
    return this.swims().find((swim) => swim.id === id);
  }

  add(id: string, plan: SwimPlan): Observable<unknown> {
    const added = this.sportApiService.addSwim(id, plan);
    return added.pipe(switchMap(() => this.refresh()));
  }

  change(id: string, plan: SwimPlan): Observable<unknown> {
    const changed = this.sportApiService.changeSwim(id, plan);
    return changed.pipe(switchMap(() => this.refresh()));
  }

  moveToTrash(id: string): Observable<unknown> {
    const moved = this.sportApiService.moveToTrash('swim', id);
    return moved.pipe(switchMap(() => this.refresh()));
  }

  restore(id: string): Observable<unknown> {
    const restored = this.sportApiService.restore('swim', id);
    return restored.pipe(switchMap(() => this.refresh()));
  }

  emptyTrash(): Observable<unknown> {
    const emptied = this.sportApiService.emptyTrash('swim');
    return emptied.pipe(switchMap(() => this.refresh()));
  }
}
