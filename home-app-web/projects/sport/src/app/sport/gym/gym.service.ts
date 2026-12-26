import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, forkJoin, switchMap, tap } from 'rxjs';
import { SportApiService } from '../data/sport-api.service';
import {
  Exercise,
  ExerciseKind,
  ExercisePlan,
  InTrash,
  TrainingPlan,
  TrainingPlanPlan,
  Workout,
  WorkoutPlan,
} from '../data/sport-models';

@Injectable({ providedIn: 'root' })
export class GymService {
  private readonly sportApiService = inject(SportApiService);
  private readonly exerciseList = signal<readonly Exercise[]>([]);
  private readonly planList = signal<readonly TrainingPlan[]>([]);
  private readonly active = signal<readonly Workout[]>([]);
  private readonly inTrash = signal<readonly InTrash<Workout>[]>([]);

  readonly exercises = this.exerciseList.asReadonly();
  readonly plans = this.planList.asReadonly();
  readonly workouts = this.active.asReadonly();
  readonly trash = this.inTrash.asReadonly();
  readonly activePlan = computed(() => this.plans().find((plan) => plan.active));
  private readonly exercisesById = computed(
    () => new Map(this.exercises().map((exercise) => [exercise.id, exercise])),
  );

  refresh(): Observable<unknown> {
    const lists = forkJoin([
      this.sportApiService.exercises(),
      this.sportApiService.plans(),
      this.sportApiService.workouts(),
      this.sportApiService.workoutTrash(),
    ]);
    return lists.pipe(
      tap(([exercises, plans, workouts, trash]) => {
        this.exerciseList.set(exercises);
        this.planList.set(plans);
        this.active.set(workouts);
        this.inTrash.set(trash);
      }),
    );
  }

  exerciseOf(id: string | null): Exercise | undefined {
    return id ? this.exercisesById().get(id) : undefined;
  }

  nameOf(exerciseId: string): string {
    return this.exerciseOf(exerciseId)?.name ?? '';
  }

  kindOf(exerciseId: string): ExerciseKind {
    return this.exerciseOf(exerciseId)?.kind ?? 'WEIGHTED';
  }

  planOf(id: string | null): TrainingPlan | undefined {
    return this.plans().find((plan) => plan.id === id);
  }

  workoutOf(id: string | null): Workout | undefined {
    return this.workouts().find((workout) => workout.id === id);
  }

  addExercise(id: string, plan: ExercisePlan): Observable<unknown> {
    const added = this.sportApiService.addExercise(id, plan);
    return added.pipe(switchMap(() => this.refresh()));
  }

  changeExercise(id: string, plan: ExercisePlan): Observable<unknown> {
    const changed = this.sportApiService.changeExercise(id, plan);
    return changed.pipe(switchMap(() => this.refresh()));
  }

  removeExercise(id: string): Observable<unknown> {
    const removed = this.sportApiService.removeExercise(id);
    return removed.pipe(switchMap(() => this.refresh()));
  }

  addPlan(id: string, plan: TrainingPlanPlan): Observable<unknown> {
    const added = this.sportApiService.addPlan(id, plan);
    return added.pipe(switchMap(() => this.refresh()));
  }

  changePlan(id: string, plan: TrainingPlanPlan): Observable<unknown> {
    const changed = this.sportApiService.changePlan(id, plan);
    return changed.pipe(switchMap(() => this.refresh()));
  }

  activatePlan(id: string): Observable<unknown> {
    const activated = this.sportApiService.activatePlan(id);
    return activated.pipe(switchMap(() => this.refresh()));
  }

  removePlan(id: string): Observable<unknown> {
    const removed = this.sportApiService.removePlan(id);
    return removed.pipe(switchMap(() => this.refresh()));
  }

  addWorkout(id: string, plan: WorkoutPlan): Observable<unknown> {
    const added = this.sportApiService.addWorkout(id, plan);
    return added.pipe(switchMap(() => this.refresh()));
  }

  changeWorkout(id: string, plan: WorkoutPlan): Observable<unknown> {
    const changed = this.sportApiService.changeWorkout(id, plan);
    return changed.pipe(switchMap(() => this.refresh()));
  }

  moveToTrash(id: string): Observable<unknown> {
    const moved = this.sportApiService.moveToTrash('workout', id);
    return moved.pipe(switchMap(() => this.refresh()));
  }

  restore(id: string): Observable<unknown> {
    const restored = this.sportApiService.restore('workout', id);
    return restored.pipe(switchMap(() => this.refresh()));
  }

  emptyTrash(): Observable<unknown> {
    const emptied = this.sportApiService.emptyTrash('workout');
    return emptied.pipe(switchMap(() => this.refresh()));
  }
}
