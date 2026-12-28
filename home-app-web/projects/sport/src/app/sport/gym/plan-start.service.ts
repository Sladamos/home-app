import { Injectable, computed, inject } from '@angular/core';
import { ClockService } from '@home-app/shell';
import { PlanDay, PlanExercise, WorkoutPlan } from '../data/sport-models';
import { SportDialogService } from '../shared/sport-dialog.service';
import { GymStatsService, NextPlanDay, Suggestion } from './gym-stats.service';
import { GymService } from './gym.service';

const USUAL_WORKOUT_SECONDS = 3600;

@Injectable({ providedIn: 'root' })
export class PlanStartService {
  private readonly gymService = inject(GymService);
  private readonly gymStatsService = inject(GymStatsService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly clockService = inject(ClockService);

  readonly next = computed<NextPlanDay | null>(() => {
    const plan = this.gymService.activePlan();
    const today = this.clockService.today();
    return plan ? this.gymStatsService.nextPlanDay(plan, this.gymService.workouts(), today) : null;
  });

  suggestionOf(target: PlanExercise): Suggestion {
    const kind = this.gymService.kindOf(target.exerciseId);
    return this.gymStatsService.suggestion(target, this.gymService.workouts(), kind);
  }

  start(day: PlanDay): void {
    const exercises = day.exercises.map((target) => {
      const suggestion = this.suggestionOf(target);
      const set = { count: suggestion.count, weightGrams: suggestion.weightGrams ?? 0 };
      return {
        exerciseId: target.exerciseId,
        sets: Array.from({ length: target.sets }, () => set),
      };
    });
    const start: WorkoutPlan = {
      day: this.clockService.today(),
      name: day.name,
      durationSeconds: USUAL_WORKOUT_SECONDS,
      note: '',
      exercises,
    };
    this.sportDialogService.startWorkout(start);
  }
}
