import { Injectable, inject } from '@angular/core';
import {
  ExerciseKind,
  PlanExercise,
  TrainingPlanPlan,
  WEEKDAYS,
  Weekday,
} from '../data/sport-models';
import { SportTextService } from '../shared/sport-text.service';

const WHOLE_NUMBER = /^\d+$/;
const MOST_SETS = 20;
const HIGHEST_COUNT = 3600;
const LARGEST_COUNT_STEP = 600;
const HEAVIEST_STEP_GRAMS = 50_000;
const NEW_DAY_ORDER: readonly Weekday[] = [
  'MONDAY',
  'WEDNESDAY',
  'FRIDAY',
  'TUESDAY',
  'THURSDAY',
  'SATURDAY',
  'SUNDAY',
];
const USUAL_WEIGHT_STEP_GRAMS = 2500;

export interface PlanExerciseDraft {
  readonly exerciseId: string;
  readonly sets: string;
  readonly from: string;
  readonly to: string;
  readonly step: string;
}

export interface PlanDayDraft {
  readonly name: string;
  readonly weekday: Weekday;
  readonly exercises: readonly PlanExerciseDraft[];
}

export interface PlanDraft {
  readonly name: string;
  readonly days: readonly PlanDayDraft[];
}

export type PlanDraftErrors = Partial<Record<'name' | 'days' | 'dayNames' | 'targets', string>>;

export type KindOf = (exerciseId: string) => ExerciseKind;

@Injectable({ providedIn: 'root' })
export class PlanDraftService {
  private readonly sportTextService = inject(SportTextService);

  empty(): PlanDraft {
    return { name: '', days: [{ name: '', weekday: 'MONDAY', exercises: [] }] };
  }

  draftOf(plan: TrainingPlanPlan, kindOf: KindOf): PlanDraft {
    return {
      name: plan.name,
      days: plan.days.map(({ name, weekday, exercises }) => ({
        name,
        weekday,
        exercises: exercises.map((exercise) => this.exerciseDraftOf(exercise, kindOf)),
      })),
    };
  }

  withNewDay(draft: PlanDraft): PlanDraft {
    const used = draft.days.map((day) => day.weekday);
    const weekday = NEW_DAY_ORDER.find((candidate) => !used.includes(candidate));
    if (!weekday) {
      return draft;
    }
    return { ...draft, days: [...draft.days, { name: '', weekday, exercises: [] }] };
  }

  newExercise(exerciseId: string, kind: ExerciseKind): PlanExerciseDraft {
    switch (kind) {
      case 'WEIGHTED':
        return {
          exerciseId,
          sets: '3',
          from: '8',
          to: '10',
          step: this.sportTextService.kilogramsToType(USUAL_WEIGHT_STEP_GRAMS),
        };
      case 'TIMED':
        return { exerciseId, sets: '3', from: '30', to: '60', step: '10' };
      default:
        return { exerciseId, sets: '3', from: '8', to: '12', step: '1' };
    }
  }

  errorsOf(draft: PlanDraft): PlanDraftErrors {
    const errors: Record<string, string> = {};
    if (!draft.name.trim()) {
      errors['name'] = 'sport.validation.planName';
    }
    const names = draft.days.map((day) => day.name.trim().toLocaleLowerCase()).filter(Boolean);
    if (!draft.days.length || new Set(names).size !== names.length) {
      errors['days'] = 'sport.validation.planDays';
    }
    if (draft.days.some((day) => !day.name.trim())) {
      errors['dayNames'] = 'sport.validation.planDayName';
    }
    const exercises = draft.days.flatMap((day) => day.exercises);
    if (exercises.some((exercise) => !this.targetIsRight(exercise))) {
      errors['targets'] = 'sport.validation.planTarget';
    }
    return errors;
  }

  targetIsRight(exercise: PlanExerciseDraft): boolean {
    const sets = this.wholeOf(exercise.sets);
    const from = this.wholeOf(exercise.from);
    const to = this.wholeOf(exercise.to);
    const step = this.wholeOf(exercise.step);
    const weightStep = this.sportTextService.readKilograms(exercise.step);
    const stepIsRight =
      (step !== null && step <= LARGEST_COUNT_STEP) ||
      (weightStep !== null && weightStep <= HEAVIEST_STEP_GRAMS);
    return (
      sets !== null &&
      sets >= 1 &&
      sets <= MOST_SETS &&
      from !== null &&
      from >= 1 &&
      to !== null &&
      to >= from &&
      to <= HIGHEST_COUNT &&
      stepIsRight
    );
  }

  planOf(draft: PlanDraft, kindOf: KindOf): TrainingPlanPlan {
    return {
      name: draft.name.trim(),
      days: draft.days.map(({ name, weekday, exercises }) => ({
        name: name.trim(),
        weekday,
        exercises: exercises.map((exercise) => this.targetOf(exercise, kindOf)),
      })),
    };
  }

  weekdays(): readonly Weekday[] {
    return WEEKDAYS;
  }

  private exerciseDraftOf(exercise: PlanExercise, kindOf: KindOf): PlanExerciseDraft {
    const step =
      kindOf(exercise.exerciseId) === 'WEIGHTED'
        ? this.sportTextService.kilogramsToType(exercise.weightStepGrams)
        : String(exercise.countStep);
    return {
      exerciseId: exercise.exerciseId,
      sets: String(exercise.sets),
      from: String(exercise.countFrom),
      to: String(exercise.countTo),
      step,
    };
  }

  private targetOf(exercise: PlanExerciseDraft, kindOf: KindOf): PlanExercise {
    const weighted = kindOf(exercise.exerciseId) === 'WEIGHTED';
    return {
      exerciseId: exercise.exerciseId,
      sets: this.wholeOf(exercise.sets) ?? 0,
      countFrom: this.wholeOf(exercise.from) ?? 0,
      countTo: this.wholeOf(exercise.to) ?? 0,
      countStep: weighted ? 1 : (this.wholeOf(exercise.step) ?? 0),
      weightStepGrams: weighted ? (this.sportTextService.readKilograms(exercise.step) ?? 0) : 0,
    };
  }

  private wholeOf(text: string): number | null {
    const typed = text.trim();
    return WHOLE_NUMBER.test(typed) ? Number(typed) : null;
  }
}
