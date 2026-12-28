import { Injectable, inject } from '@angular/core';
import { Workout, WorkoutPlan, WorkoutSet } from '../data/sport-models';
import { SportTextService } from '../shared/sport-text.service';

const WHOLE_NUMBER = /^\d+$/;
const LONGEST_MINUTES = 1440;
const HIGHEST_COUNT = 3600;
const HEAVIEST_GRAMS = 1_000_000;
const MINUTE = 60;
const GRAMS_IN_KILOGRAM = 1000;

export interface SetDraft {
  readonly count: string;
  readonly weight: string;
}

export interface WorkoutExerciseDraft {
  readonly exerciseId: string;
  readonly sets: readonly SetDraft[];
}

export interface WorkoutDraft {
  readonly day: string;
  readonly name: string;
  readonly minutes: string;
  readonly note: string;
  readonly exercises: readonly WorkoutExerciseDraft[];
}

export type WorkoutDraftErrors = Partial<
  Record<'day' | 'name' | 'minutes' | 'exercises' | 'sets', string>
>;

@Injectable({ providedIn: 'root' })
export class WorkoutDraftService {
  private readonly sportTextService = inject(SportTextService);

  empty(day: string): WorkoutDraft {
    return { day, name: '', minutes: '60', note: '', exercises: [] };
  }

  draftOf(workout: WorkoutPlan | Workout): WorkoutDraft {
    const { day, name, note, durationSeconds } = workout;
    const minutes = durationSeconds ? String(Math.round(durationSeconds / MINUTE)) : '';
    const exercises = workout.exercises.map(({ exerciseId, sets }) => ({
      exerciseId,
      sets: sets.map((set) => this.setDraftOf(set)),
    }));
    return { day, name, minutes, note, exercises };
  }

  setDraftOf(set: WorkoutSet): SetDraft {
    const weight = set.weightGrams ? this.sportTextService.kilogramsToType(set.weightGrams) : '';
    return { count: String(set.count), weight };
  }

  errorsOf(draft: WorkoutDraft): WorkoutDraftErrors {
    const errors: Record<string, string> = {};
    if (!draft.day) {
      errors['day'] = 'sport.validation.workoutDay';
    }
    if (!draft.name.trim()) {
      errors['name'] = 'sport.validation.workoutName';
    }
    if (draft.minutes.trim() && this.minutesOf(draft) === null) {
      errors['minutes'] = 'sport.validation.workoutDuration';
    }
    if (!draft.exercises.length) {
      errors['exercises'] = 'sport.validation.workoutExercises';
    }
    const wrongSets = draft.exercises.some(
      (exercise) => !exercise.sets.length || exercise.sets.some((set) => !this.setOf(set)),
    );
    if (wrongSets) {
      errors['sets'] = 'sport.validation.workoutSet';
    }
    return errors;
  }

  planOf(draft: WorkoutDraft): WorkoutPlan {
    const minutes = this.minutesOf(draft);
    return {
      day: draft.day,
      name: draft.name.trim(),
      durationSeconds: minutes ? minutes * MINUTE : null,
      note: draft.note.trim(),
      exercises: draft.exercises.map(({ exerciseId, sets }) => ({
        exerciseId,
        sets: sets.map((set) => this.setOf(set) ?? { count: 0, weightGrams: 0 }),
      })),
    };
  }

  setOf(set: SetDraft): WorkoutSet | null {
    const typed = set.count.trim();
    const count = WHOLE_NUMBER.test(typed) ? Number(typed) : 0;
    const weightGrams = set.weight.trim() ? this.sportTextService.readKilograms(set.weight) : 0;
    if (count < 1 || count > HIGHEST_COUNT || weightGrams === null) {
      return null;
    }
    return weightGrams <= HEAVIEST_GRAMS ? { count, weightGrams } : null;
  }

  volumeKilograms(draft: WorkoutDraft): number {
    const grams = draft.exercises
      .flatMap((exercise) => exercise.sets)
      .map((set) => this.setOf(set))
      .reduce((sum, set) => sum + (set ? set.count * set.weightGrams : 0), 0);
    return grams / GRAMS_IN_KILOGRAM;
  }

  private minutesOf(draft: WorkoutDraft): number | null {
    const typed = draft.minutes.trim();
    const minutes = WHOLE_NUMBER.test(typed) ? Number(typed) : 0;
    return minutes >= 1 && minutes <= LONGEST_MINUTES ? minutes : null;
  }
}
