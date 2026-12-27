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
import { ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { EXERCISE_KINDS, ExercisePlan } from '../data/sport-models';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportModal } from '../shared/sport-modal';
import { SportSavingService } from '../shared/sport-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { GymService } from './gym.service';

@Component({
  selector: 'app-exercise-form',
  imports: [A11yModule, SportModal, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <app-sport-modal
        size="narrow"
        testId="exercise-form"
        [heading]="exerciseId() ? t('sport.gym.exercise.edit') : t('sport.gym.exercise.new')"
        [changed]="changed()"
        (closed)="leave()"
      >
        <form class="task-form" novalidate (submit)="save($event)">
          <div class="labelled">
            <label class="label" for="exercise-name">{{ t('sport.gym.exerciseName') }}</label>
            <input
              class="in"
              id="exercise-name"
              maxlength="100"
              autocomplete="off"
              cdkFocusInitial
              data-testid="exercise-name"
              [value]="draft().name"
              [attr.aria-invalid]="!!problem()"
              (input)="changeName($event)"
            />
            @if (problem(); as shown) {
              <span class="msg" role="alert">{{ t(shown) }}</span>
            }
          </div>
          <div class="labelled">
            <span class="label" id="exercise-kind-label">{{ t('sport.gym.exerciseKind') }}</span>
            <div class="seg" role="group" aria-labelledby="exercise-kind-label">
              @for (kind of kinds; track kind) {
                <button
                  type="button"
                  [attr.data-testid]="'exercise-kind-' + kind"
                  [attr.aria-pressed]="draft().kind === kind"
                  (click)="draft.set({ name: draft().name, kind })"
                >
                  {{ t('sport.gym.kinds.' + kind) }}
                </button>
              }
            </div>
          </div>
          <div class="d-footer" [class.dirty]="changed()">
            @if (exerciseId()) {
              <button
                type="button"
                class="btn danger left"
                data-testid="remove-exercise"
                [disabled]="sportSavingService.saving()"
                (click)="remove()"
              >
                {{ t('sport.gym.exercise.remove') }}
              </button>
            }
            @if (changed()) {
              <span class="note">{{ t('sport.form.unsaved') }}</span>
            }
            <button type="button" class="btn" data-testid="cancel" (click)="leave()">
              {{ t('app.cancel') }}
            </button>
            <button
              type="submit"
              class="btn primary"
              data-testid="save"
              [disabled]="sportSavingService.saving()"
            >
              {{ exerciseId() ? t('sport.save') : t('sport.add') }}
            </button>
          </div>
        </form>
      </app-sport-modal>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ExerciseForm implements OnInit {
  private readonly gymService = inject(GymService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly sportSavingService = inject(SportSavingService);

  readonly exerciseId = input<string | null>(null);
  private readonly newExerciseId = crypto.randomUUID();

  protected readonly kinds = EXERCISE_KINDS;
  protected readonly draft = signal<ExercisePlan>({ name: '', kind: 'WEIGHTED' });
  private readonly saved = signal<ExercisePlan>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly problem = computed(() =>
    this.submitted() && !this.draft().name.trim() ? 'sport.validation.exerciseName' : null,
  );

  ngOnInit(): void {
    const exercise = this.gymService.exerciseOf(this.exerciseId());
    if (exercise) {
      const draft = { name: exercise.name, kind: exercise.kind };
      this.draft.set(draft);
      this.saved.set(draft);
    }
  }

  protected changeName(event: Event): void {
    const { value } = event.target as HTMLInputElement;
    this.draft.update((draft) => ({ ...draft, name: value }));
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (this.problem()) {
      return;
    }
    const exerciseId = this.exerciseId();
    const plan = { ...this.draft(), name: this.draft().name.trim() };
    const saving = exerciseId
      ? this.gymService.changeExercise(exerciseId, plan)
      : this.gymService.addExercise(this.newExerciseId, plan);
    this.sportSavingService.save(saving, () => {
      this.sportDialogService.close();
      const messageKey = exerciseId ? 'sport.toast.saved' : 'sport.gym.exercise.added';
      this.toastService.show({ messageKey });
    });
  }

  protected remove(): void {
    const exerciseId = this.exerciseId();
    if (!exerciseId) {
      return;
    }
    this.sportSavingService.save(this.gymService.removeExercise(exerciseId), () => {
      this.sportDialogService.close();
      this.toastService.show({ messageKey: 'sport.gym.exercise.removed' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.sportDialogService.close());
  }
}
