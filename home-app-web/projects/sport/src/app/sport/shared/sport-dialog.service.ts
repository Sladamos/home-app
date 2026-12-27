import { Injectable, signal } from '@angular/core';
import { WorkoutPlan } from '../data/sport-models';

export type OpenSportDialog =
  | { readonly kind: 'swim'; readonly id: string | null }
  | { readonly kind: 'weight'; readonly id: string | null }
  | { readonly kind: 'bloodPressure'; readonly id: string | null }
  | { readonly kind: 'exercise'; readonly id: string | null }
  | { readonly kind: 'plan'; readonly id: string | null }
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

  close(): void {
    this.opened.set(null);
  }
}
