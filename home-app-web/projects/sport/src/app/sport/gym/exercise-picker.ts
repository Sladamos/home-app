import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  inject,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { EXERCISE_KINDS, ExerciseKind } from '../data/sport-models';
import { SportSavingService } from '../shared/sport-saving.service';
import { GymService } from './gym.service';

const NEW_EXERCISE = 'new';

@Component({
  selector: 'app-exercise-picker',
  imports: [TranslocoDirective],
  template: `
    <div class="exercise-picker" *transloco="let t">
      <select
        #picker
        class="in"
        data-testid="exercise-pick"
        [attr.aria-label]="t('sport.gym.addExercise')"
        (change)="pick($event)"
      >
        <option value="">{{ t('sport.gym.addExercise') }}</option>
        @for (exercise of gymService.exercises(); track exercise.id) {
          <option [value]="exercise.id">{{ exercise.name }}</option>
        }
        <option [value]="newExercise">{{ t('sport.gym.newExercise') }}</option>
      </select>
      @if (creating()) {
        <div class="new-exercise" data-testid="new-exercise">
          <input
            #nameField
            class="in"
            maxlength="100"
            autocomplete="off"
            data-testid="new-exercise-name"
            [attr.aria-label]="t('sport.gym.exerciseName')"
            [attr.aria-invalid]="!!problem()"
            [value]="name()"
            (input)="typeName($event)"
            (keydown.enter)="create($event)"
          />
          <div class="seg" role="group" [attr.aria-label]="t('sport.gym.exerciseKind')">
            @for (choice of kinds; track choice) {
              <button
                type="button"
                [attr.data-testid]="'new-exercise-kind-' + choice"
                [attr.aria-pressed]="kind() === choice"
                (click)="kind.set(choice)"
              >
                {{ t('sport.gym.kinds.' + choice) }}
              </button>
            }
          </div>
          <button
            type="button"
            class="btn small"
            data-testid="new-exercise-add"
            [disabled]="sportSavingService.saving()"
            (click)="create($event)"
          >
            {{ t('sport.add') }}
          </button>
          <button type="button" class="btn small" (click)="creating.set(false)">
            {{ t('app.cancel') }}
          </button>
          @if (problem(); as shown) {
            <span class="msg" role="alert">{{ t(shown) }}</span>
          }
        </div>
      }
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ExercisePicker {
  protected readonly gymService = inject(GymService);
  protected readonly sportSavingService = inject(SportSavingService);

  readonly picked = output<string>();

  protected readonly newExercise = NEW_EXERCISE;
  protected readonly kinds = EXERCISE_KINDS;
  protected readonly creating = signal(false);
  protected readonly name = signal('');
  protected readonly kind = signal<ExerciseKind>('WEIGHTED');
  protected readonly problem = signal<string | null>(null);
  private readonly nameField = viewChild<ElementRef<HTMLInputElement>>('nameField');
  private readonly picker = viewChild.required<ElementRef<HTMLSelectElement>>('picker');

  protected pick(event: Event): void {
    const select = event.target as HTMLSelectElement;
    const chosen = select.value;
    select.value = '';
    if (chosen === NEW_EXERCISE) {
      this.creating.set(true);
      this.problem.set(null);
      queueMicrotask(() => this.nameField()?.nativeElement.focus());
    } else if (chosen) {
      this.picked.emit(chosen);
    }
  }

  protected typeName(event: Event): void {
    this.name.set((event.target as HTMLInputElement).value);
  }

  protected create(event: Event): void {
    event.preventDefault();
    const name = this.name().trim();
    if (!name) {
      this.problem.set('sport.validation.exerciseName');
      return;
    }
    const id = crypto.randomUUID();
    const adding = this.gymService.addExercise(id, { name, kind: this.kind() });
    this.sportSavingService.save(adding, () => {
      this.creating.set(false);
      this.name.set('');
      this.picked.emit(id);
      this.picker().nativeElement.focus();
    });
  }
}
