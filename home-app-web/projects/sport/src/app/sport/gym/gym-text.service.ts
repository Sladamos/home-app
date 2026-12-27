import { Injectable, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { ExerciseKind, PlanExercise, WorkoutSet } from '../data/sport-models';

const GRAMS_IN_KILOGRAM = 1000;
const GRAMS_IN_TENTH = 100;
const GRAMS_IN_HUNDREDTH = 10;
const TIMES = '\u00a0×\u00a0';
const SECONDS = '\u00a0s';

@Injectable({ providedIn: 'root' })
export class GymTextService {
  private readonly localFormatService = inject(LocalFormatService);

  kilograms(grams: number): string {
    const digits =
      grams % GRAMS_IN_KILOGRAM === 0
        ? 0
        : grams % GRAMS_IN_TENTH === 0
          ? 1
          : grams % GRAMS_IN_HUNDREDTH === 0
            ? 2
            : 3;
    return this.localFormatService.number(grams / GRAMS_IN_KILOGRAM, digits);
  }

  set(set: WorkoutSet, kind: ExerciseKind): string {
    if (kind === 'TIMED') {
      return `${set.count}${SECONDS}`;
    }
    return set.weightGrams
      ? `${set.count}${TIMES}${this.kilograms(set.weightGrams)}`
      : `${set.count}`;
  }

  sets(sets: readonly WorkoutSet[], kind: ExerciseKind): string {
    return sets.map((set) => this.set(set, kind)).join(', ');
  }

  target(target: PlanExercise, kind: ExerciseKind): string {
    const range =
      target.countFrom === target.countTo
        ? `${target.countFrom}`
        : `${target.countFrom}–${target.countTo}`;
    return `${target.sets}${TIMES}${range}${kind === 'TIMED' ? SECONDS : ''}`;
  }
}
