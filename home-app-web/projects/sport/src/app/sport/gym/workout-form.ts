import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { ClockService, DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { WorkoutPlan } from '../data/sport-models';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportModal } from '../shared/sport-modal';
import { SportSavingService } from '../shared/sport-saving.service';
import { SportTextService } from '../shared/sport-text.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { ExercisePicker } from './exercise-picker';
import { GymStatsService } from './gym-stats.service';
import { GymTextService } from './gym-text.service';
import { GymService } from './gym.service';
import {
  SetDraft,
  WorkoutDraft,
  WorkoutDraftErrors,
  WorkoutDraftService,
  WorkoutExerciseDraft,
} from './workout-draft.service';

const FIRST_SETS = 3;

type TextField = 'name' | 'minutes' | 'note';

@Component({
  selector: 'app-workout-form',
  imports: [A11yModule, DateField, ExercisePicker, SportModal, TranslocoDirective],
  templateUrl: './workout-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WorkoutForm implements OnInit {
  private readonly gymService = inject(GymService);
  private readonly gymStatsService = inject(GymStatsService);
  private readonly gymTextService = inject(GymTextService);
  private readonly workoutDraftService = inject(WorkoutDraftService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  private readonly clockService = inject(ClockService);
  protected readonly sportTextService = inject(SportTextService);
  protected readonly sportSavingService = inject(SportSavingService);

  readonly workoutId = input<string | null>(null);
  readonly start = input<WorkoutPlan | null>(null);
  private readonly newWorkoutId = crypto.randomUUID();

  protected readonly draft = signal<WorkoutDraft>(
    this.workoutDraftService.empty(this.clockService.today()),
  );
  private readonly saved = signal<WorkoutDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<WorkoutDraftErrors>(() =>
    this.submitted() ? this.workoutDraftService.errorsOf(this.draft()) : {},
  );
  protected readonly names = computed(() => {
    const planDays = this.gymService.plans().flatMap((plan) => plan.days.map((day) => day.name));
    const done = this.gymService.workouts().map((workout) => workout.name);
    return [...new Set([...planDays, ...done])];
  });
  protected readonly exercises = computed(() =>
    this.draft().exercises.map((exercise) => this.rowOf(exercise)),
  );
  protected readonly volume = computed(() =>
    this.sportTextService.whole(this.workoutDraftService.volumeKilograms(this.draft())),
  );
  protected readonly setCount = computed(() =>
    this.draft().exercises.reduce((sum, exercise) => sum + exercise.sets.length, 0),
  );

  ngOnInit(): void {
    const workout = this.gymService.workoutOf(this.workoutId());
    const start = this.start();
    const shown = workout ?? (start ? { ...start, day: this.clockService.today() } : null);
    if (shown) {
      const draft = this.workoutDraftService.draftOf(shown);
      this.draft.set(draft);
      this.saved.set(draft);
    }
  }

  protected change(change: Partial<WorkoutDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeText(field: TextField, event: Event): void {
    const { value } = event.target as HTMLInputElement | HTMLTextAreaElement;
    this.change({ [field]: value });
  }

  protected addExercise(exerciseId: string): void {
    const last = this.gymStatsService.lastOf(
      exerciseId,
      this.gymService.workouts(),
      this.workoutId(),
    );
    const sets = last
      ? last.sets.map((set) => this.workoutDraftService.setDraftOf(set))
      : Array.from({ length: FIRST_SETS }, () => ({ count: '', weight: '' }));
    this.changeExercises((exercises) => [...exercises, { exerciseId, sets }]);
  }

  protected removeExercise(place: number): void {
    this.changeExercises((exercises) => exercises.filter((_, index) => index !== place));
  }

  protected addSet(place: number): void {
    this.changeSets(place, (sets) => [...sets, sets.at(-1) ?? { count: '', weight: '' }]);
  }

  protected removeSet(place: number, setPlace: number): void {
    this.changeSets(place, (sets) => sets.filter((_, index) => index !== setPlace));
  }

  protected changeSet(place: number, setPlace: number, field: keyof SetDraft, event: Event): void {
    const { value } = event.target as HTMLInputElement;
    this.changeSets(place, (sets) =>
      sets.map((set, index) => (index === setPlace ? { ...set, [field]: value } : set)),
    );
  }

  protected setIsWrong(set: SetDraft): boolean {
    return !!this.errors().sets && !this.workoutDraftService.setOf(set);
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const workoutId = this.workoutId();
    const plan = this.workoutDraftService.planOf(this.draft());
    const saving = workoutId
      ? this.gymService.changeWorkout(workoutId, plan)
      : this.gymService.addWorkout(this.newWorkoutId, plan);
    this.sportSavingService.save(saving, () => {
      this.sportDialogService.close();
      const messageKey = workoutId ? 'sport.toast.saved' : 'sport.gym.workout.added';
      this.toastService.show({ messageKey });
    });
  }

  protected moveToTrash(): void {
    const workoutId = this.workoutId();
    if (!workoutId) {
      return;
    }
    const moving = this.gymService.moveToTrash(workoutId);
    this.sportSavingService.save(moving, () => {
      this.sportDialogService.close();
      this.toastService.show({
        messageKey: 'sport.gym.workout.trashed',
        undo: () =>
          this.sportSavingService.save(this.gymService.restore(workoutId), () => undefined),
      });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.sportDialogService.close());
  }

  private rowOf(exercise: WorkoutExerciseDraft) {
    const { exerciseId } = exercise;
    const kind = this.gymService.kindOf(exerciseId);
    const workouts = this.gymService.workouts();
    const last = this.gymStatsService.lastOf(exerciseId, workouts, this.workoutId());
    const best = this.gymStatsService.bestOneRepMaxGrams(exerciseId, workouts, this.workoutId());
    const record =
      best > 0 &&
      exercise.sets.some((typed) => {
        const set = this.workoutDraftService.setOf(typed);
        return !!set && this.gymStatsService.oneRepMaxGrams(set) > best;
      });
    return {
      exercise,
      name: this.gymService.nameOf(exerciseId),
      timed: kind === 'TIMED',
      last: last ? this.gymTextService.sets(last.sets, kind) : null,
      record,
    };
  }

  private changeExercises(
    change: (exercises: readonly WorkoutExerciseDraft[]) => readonly WorkoutExerciseDraft[],
  ): void {
    this.draft.update((draft) => ({ ...draft, exercises: change(draft.exercises) }));
  }

  private changeSets(
    place: number,
    change: (sets: readonly SetDraft[]) => readonly SetDraft[],
  ): void {
    this.changeExercises((exercises) =>
      exercises.map((exercise, index) =>
        index === place ? { ...exercise, sets: change(exercise.sets) } : exercise,
      ),
    );
  }
}
