import { Injectable, inject } from '@angular/core';
import {
  ExerciseKind,
  PlanDay,
  PlanExercise,
  TrainingPlan,
  WEEKDAYS,
  Workout,
  WorkoutExercise,
  WorkoutSet,
} from '../data/sport-models';
import { SportDayService } from '../shared/sport-day.service';

const WEEKS_SHOWN = 12;
const LONGEST_STREAK = 520;
const GRAMS_IN_KILOGRAM = 1000;
const KILOGRAMS_IN_TONNE = 1000;
const REPS_PER_THIRTIETH = 30;

export interface Suggestion {
  readonly count: number;
  readonly weightGrams: number | null;
  readonly up: boolean;
  readonly last: WorkoutExercise | null;
}

export interface NextPlanDay {
  readonly day: PlanDay;
  readonly date: string;
  readonly late: boolean;
}

export interface GymWeek {
  readonly weekStart: string;
  readonly tonnes: number;
}

export interface DatedSet extends WorkoutSet {
  readonly day: string;
}

export interface ExerciseRecord {
  readonly best: DatedSet;
  readonly heaviestGrams: number;
  readonly longestCount: number;
  readonly sets: number;
}

export interface ExerciseHistory {
  readonly day: string;
  readonly top: WorkoutSet;
  readonly oneRepMaxGrams: number;
  readonly volumeKilograms: number;
}

@Injectable({ providedIn: 'root' })
export class GymStatsService {
  private readonly sportDayService = inject(SportDayService);

  oneRepMaxGrams(set: WorkoutSet): number {
    return Math.round(set.weightGrams * (1 + set.count / REPS_PER_THIRTIETH));
  }

  volumeKilograms(workout: Workout): number {
    return workout.exercises.reduce((sum, exercise) => sum + this.exerciseVolume(exercise), 0);
  }

  setCount(workout: Workout): number {
    return workout.exercises.reduce((sum, exercise) => sum + exercise.sets.length, 0);
  }

  suggestion(target: PlanExercise, workouts: readonly Workout[], kind: ExerciseKind): Suggestion {
    const last = this.lastOf(target.exerciseId, workouts, null);
    if (!last || !last.sets.length) {
      return { count: target.countFrom, weightGrams: null, up: false, last: null };
    }
    const done =
      last.sets.length >= target.sets && last.sets.every((set) => set.count >= target.countTo);
    const top = Math.max(...last.sets.map((set) => set.weightGrams));
    if (kind === 'WEIGHTED') {
      const up = done && target.weightStepGrams > 0;
      const weightGrams = up ? top + target.weightStepGrams : top;
      return { count: target.countFrom, weightGrams, up, last };
    }
    const up = done && target.countStep > 0;
    const fewest = Math.min(...last.sets.map((set) => set.count));
    const count = up ? fewest + target.countStep : target.countTo;
    return { count, weightGrams: top, up, last };
  }

  nextPlanDay(plan: TrainingPlan, workouts: readonly Workout[], today: string): NextPlanDay | null {
    const days = [...plan.days].sort(
      (first, second) => this.weekdayOf(first) - this.weekdayOf(second),
    );
    if (!days.length) {
      return null;
    }
    const weekday = this.isoWeekday(today);
    const weekStart = this.sportDayService.weekStart(today);
    const open = days.filter((day) => !this.doneIn(day, workouts, weekStart));
    const next = open.find((day) => this.weekdayOf(day) >= weekday) ?? open[0];
    if (next) {
      const ahead = Math.max(0, this.weekdayOf(next) - weekday);
      const date = this.sportDayService.addDays(today, ahead);
      return { day: next, date, late: this.weekdayOf(next) < weekday };
    }
    const date = this.sportDayService.addDays(today, 7 - weekday + this.weekdayOf(days[0]));
    return { day: days[0], date, late: false };
  }

  doneThisWeek(day: PlanDay, workouts: readonly Workout[], today: string): Workout | undefined {
    const weekStart = this.sportDayService.weekStart(today);
    return this.doneIn(day, workouts, weekStart);
  }

  fullWeeksInARow(plan: TrainingPlan, workouts: readonly Workout[], today: string): number {
    if (!plan.days.length) {
      return 0;
    }
    const thisWeek = this.sportDayService.weekStart(today);
    let weeks = 0;
    while (weeks < LONGEST_STREAK) {
      const weekStart = this.sportDayService.addDays(thisWeek, -7 * (weeks + 1));
      if (!plan.days.every((day) => this.doneIn(day, workouts, weekStart))) {
        break;
      }
      weeks++;
    }
    return weeks;
  }

  weeks(workouts: readonly Workout[], today: string): readonly GymWeek[] {
    const thisWeek = this.sportDayService.weekStart(today);
    return Array.from({ length: WEEKS_SHOWN }, (_, index) => {
      const weekStart = this.sportDayService.addDays(thisWeek, -7 * (WEEKS_SHOWN - 1 - index));
      const kilograms = this.inWeek(workouts, weekStart).reduce(
        (sum, workout) => sum + this.volumeKilograms(workout),
        0,
      );
      return { weekStart, tonnes: kilograms / KILOGRAMS_IN_TONNE };
    });
  }

  recordOf(exerciseId: string, workouts: readonly Workout[]): ExerciseRecord | null {
    const sets = workouts.flatMap((workout) =>
      this.setsOf(exerciseId, workout).map((set) => ({ ...set, day: workout.day })),
    );
    if (!sets.length) {
      return null;
    }
    const best = sets.reduce((first, second) => this.better(first, second));
    return {
      best,
      heaviestGrams: Math.max(...sets.map((set) => set.weightGrams)),
      longestCount: Math.max(...sets.map((set) => set.count)),
      sets: sets.length,
    };
  }

  historyOf(exerciseId: string, workouts: readonly Workout[]): readonly ExerciseHistory[] {
    const withExercise = workouts.filter((workout) => this.setsOf(exerciseId, workout).length);
    const oldestFirst = [...withExercise].sort((first, second) =>
      first.day.localeCompare(second.day),
    );
    return oldestFirst.map((workout) => {
      const sets = this.setsOf(exerciseId, workout);
      const top = sets.reduce((first, second) => this.better(first, second));
      const volumeKilograms = this.exerciseVolume({ exerciseId, sets });
      return { day: workout.day, top, oneRepMaxGrams: this.oneRepMaxGrams(top), volumeKilograms };
    });
  }

  lastOf(
    exerciseId: string,
    workouts: readonly Workout[],
    exceptId: string | null,
  ): WorkoutExercise | undefined {
    const earlier = workouts.filter(
      (workout) => workout.id !== exceptId && this.setsOf(exerciseId, workout).length,
    );
    const newest = earlier.reduce<Workout | undefined>(
      (found, workout) => (!found || workout.day > found.day ? workout : found),
      undefined,
    );
    return newest?.exercises.find((exercise) => exercise.exerciseId === exerciseId);
  }

  bestOneRepMaxGrams(
    exerciseId: string,
    workouts: readonly Workout[],
    exceptId: string | null,
  ): number {
    const sets = workouts
      .filter((workout) => workout.id !== exceptId)
      .flatMap((workout) => this.setsOf(exerciseId, workout));
    return Math.max(0, ...sets.map((set) => this.oneRepMaxGrams(set)));
  }

  private better<T extends WorkoutSet>(first: T, second: T): T {
    const firstMax = this.oneRepMaxGrams(first);
    const secondMax = this.oneRepMaxGrams(second);
    if (firstMax !== secondMax) {
      return secondMax > firstMax ? second : first;
    }
    return second.count > first.count ? second : first;
  }

  private setsOf(exerciseId: string, workout: Workout): readonly WorkoutSet[] {
    return workout.exercises
      .filter((exercise) => exercise.exerciseId === exerciseId)
      .flatMap((exercise) => exercise.sets);
  }

  private exerciseVolume(exercise: WorkoutExercise): number {
    const grams = exercise.sets.reduce((sum, set) => sum + set.count * set.weightGrams, 0);
    return grams / GRAMS_IN_KILOGRAM;
  }

  private doneIn(
    day: PlanDay,
    workouts: readonly Workout[],
    weekStart: string,
  ): Workout | undefined {
    const name = day.name.trim().toLocaleLowerCase();
    return this.inWeek(workouts, weekStart).find(
      (workout) => workout.name.trim().toLocaleLowerCase() === name,
    );
  }

  private inWeek(workouts: readonly Workout[], weekStart: string): readonly Workout[] {
    const weekEnd = this.sportDayService.addDays(weekStart, 6);
    return workouts.filter((workout) => workout.day >= weekStart && workout.day <= weekEnd);
  }

  private weekdayOf(day: PlanDay): number {
    return WEEKDAYS.indexOf(day.weekday) + 1;
  }

  private isoWeekday(isoDate: string): number {
    const weekStart = this.sportDayService.weekStart(isoDate);
    return this.sportDayService.daysBetween(weekStart, isoDate) + 1;
  }
}
