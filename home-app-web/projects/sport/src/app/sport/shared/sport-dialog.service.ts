import { Injectable, signal } from '@angular/core';
import { TrailKind, WorkoutPlan } from '../data/sport-models';
import { TrailMode } from '../trail/trail-draft.service';

export type OpenSportDialog =
  | { readonly kind: 'swim'; readonly id: string | null }
  | { readonly kind: 'weight'; readonly id: string | null }
  | { readonly kind: 'bloodPressure'; readonly id: string | null }
  | { readonly kind: 'exercise'; readonly id: string | null }
  | { readonly kind: 'plan'; readonly id: string | null }
  | { readonly kind: 'cruise'; readonly id: string | null }
  | { readonly kind: 'logbook'; readonly cruiseId: string; readonly id: string | null }
  | {
      readonly kind: 'trail';
      readonly mode: TrailMode;
      readonly trailKind: TrailKind;
      readonly id: string | null;
      readonly alongRouteId: string | null;
    }
  | {
      readonly kind: 'workout';
      readonly id: string | null;
      readonly start: WorkoutPlan | null;
    };

@Injectable({ providedIn: 'root' })
export class SportDialogService {
  private readonly opened = signal<OpenSportDialog | null>(null);

  readonly current = this.opened.asReadonly();

  openSwim(id: string | null): void {
    this.opened.set({ kind: 'swim', id });
  }

  openWeight(id: string | null): void {
    this.opened.set({ kind: 'weight', id });
  }

  openBloodPressure(id: string | null): void {
    this.opened.set({ kind: 'bloodPressure', id });
  }

  openExercise(id: string | null): void {
    this.opened.set({ kind: 'exercise', id });
  }

  openPlan(id: string | null): void {
    this.opened.set({ kind: 'plan', id });
  }

  openWorkout(id: string | null): void {
    this.opened.set({ kind: 'workout', id, start: null });
  }

  startWorkout(start: WorkoutPlan): void {
    this.opened.set({ kind: 'workout', id: null, start });
  }

  openTrip(trailKind: TrailKind, id: string | null): void {
    this.opened.set({ kind: 'trail', mode: 'trip', trailKind, id, alongRouteId: null });
  }

  startTripAlong(trailKind: TrailKind, routeId: string): void {
    this.opened.set({ kind: 'trail', mode: 'trip', trailKind, id: null, alongRouteId: routeId });
  }

  openRoute(trailKind: TrailKind, id: string | null): void {
    this.opened.set({ kind: 'trail', mode: 'route', trailKind, id, alongRouteId: null });
  }

  openCruise(id: string | null): void {
    this.opened.set({ kind: 'cruise', id });
  }

  openLogbookEntry(cruiseId: string, id: string | null): void {
    this.opened.set({ kind: 'logbook', cruiseId, id });
  }

  close(): void {
    this.opened.set(null);
  }
}
