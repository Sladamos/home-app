import { Injectable, inject, signal } from '@angular/core';
import { Observable, forkJoin, switchMap, tap } from 'rxjs';
import { SportApiService } from '../data/sport-api.service';
import {
  Cruise,
  CruisePlan,
  InTrash,
  LogbookPlan,
  TrashedCruise,
  Waypoint,
} from '../data/sport-models';

@Injectable({ providedIn: 'root' })
export class SailingService {
  private readonly sportApiService = inject(SportApiService);
  private readonly allCruises = signal<readonly Cruise[]>([]);
  private readonly cruisesInTrash = signal<readonly InTrash<TrashedCruise>[]>([]);
  private readonly chosenId = signal<string | null>(null);

  readonly cruises = this.allCruises.asReadonly();
  readonly trash = this.cruisesInTrash.asReadonly();
  readonly chosen = this.chosenId.asReadonly();

  choose(id: string): void {
    this.chosenId.set(id);
  }

  refresh(): Observable<unknown> {
    const lists = forkJoin([this.sportApiService.cruises(), this.sportApiService.cruiseTrash()]);
    return lists.pipe(
      tap(([cruises, trash]) => {
        this.allCruises.set(cruises);
        this.cruisesInTrash.set(trash);
      }),
    );
  }

  cruiseOf(id: string | null): Cruise | undefined {
    return this.cruises().find((cruise) => cruise.id === id);
  }

  saveCruise(id: string, plan: CruisePlan): Observable<unknown> {
    const waypoints = this.cruiseOf(id)?.waypoints ?? [];
    const saved = this.sportApiService.putCruise(id, plan, waypoints);
    return saved.pipe(switchMap(() => this.refresh()));
  }

  changeWaypoints(id: string, waypoints: readonly Waypoint[]): Observable<unknown> {
    const changed = this.sportApiService.changeWaypoints(id, waypoints);
    return changed.pipe(switchMap(() => this.refresh()));
  }

  saveEntry(cruiseId: string, entryId: string, plan: LogbookPlan): Observable<unknown> {
    const saved = this.sportApiService.putLogbookEntry(cruiseId, entryId, plan);
    return saved.pipe(switchMap(() => this.refresh()));
  }

  removeEntry(cruiseId: string, entryId: string): Observable<unknown> {
    const removed = this.sportApiService.removeLogbookEntry(cruiseId, entryId);
    return removed.pipe(switchMap(() => this.refresh()));
  }

  moveToTrash(id: string): Observable<unknown> {
    const moved = this.sportApiService.moveToTrash('cruise', id);
    return moved.pipe(switchMap(() => this.refresh()));
  }

  restore(id: string): Observable<unknown> {
    const restored = this.sportApiService.restore('cruise', id);
    return restored.pipe(switchMap(() => this.refresh()));
  }

  emptyTrash(): Observable<unknown> {
    const emptied = this.sportApiService.emptyTrash('cruise');
    return emptied.pipe(switchMap(() => this.refresh()));
  }
}
