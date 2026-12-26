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
import { ConfirmService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { WEEKDAYS, Weekday } from '../data/sport-models';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportModal } from '../shared/sport-modal';
import { SportSavingService } from '../shared/sport-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { ExercisePicker } from './exercise-picker';
import { GymService } from './gym.service';
import {
  KindOf,
  PlanDayDraft,
  PlanDraft,
  PlanDraftErrors,
  PlanDraftService,
  PlanExerciseDraft,
} from './plan-draft.service';

const MOST_DAYS = 7;

@Component({
  selector: 'app-plan-form',
  imports: [A11yModule, ExercisePicker, SportModal, TranslocoDirective],
  templateUrl: './plan-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PlanForm implements OnInit {
  protected readonly gymService = inject(GymService);
  private readonly planDraftService = inject(PlanDraftService);
  private readonly sportDialogService = inject(SportDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);
  protected readonly sportSavingService = inject(SportSavingService);

  readonly planId = input<string | null>(null);
  private readonly newPlanId = crypto.randomUUID();
  private readonly kindOf: KindOf = (exerciseId) => this.gymService.kindOf(exerciseId);

  protected readonly weekdays = WEEKDAYS;
  protected readonly mostDays = MOST_DAYS;
  protected readonly draft = signal<PlanDraft>(this.planDraftService.empty());
  private readonly saved = signal<PlanDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<PlanDraftErrors>(() =>
    this.submitted() ? this.planDraftService.errorsOf(this.draft()) : {},
  );

  ngOnInit(): void {
    const plan = this.gymService.planOf(this.planId());
    if (plan) {
      const draft = this.planDraftService.draftOf(plan, this.kindOf);
      this.draft.set(draft);
      this.saved.set(draft);
    }
  }

  protected changeName(event: Event): void {
    const { value } = event.target as HTMLInputElement;
    this.draft.update((draft) => ({ ...draft, name: value }));
  }

  protected changeDayName(place: number, event: Event): void {
    const { value } = event.target as HTMLInputElement;
    this.changeDay(place, (day) => ({ ...day, name: value }));
  }

  protected changeWeekday(place: number, event: Event): void {
    const weekday = (event.target as HTMLSelectElement).value as Weekday;
    this.changeDay(place, (day) => ({ ...day, weekday }));
  }

  protected addDay(): void {
    this.draft.update((draft) => this.planDraftService.withNewDay(draft));
  }

  protected removeDay(place: number): void {
    this.draft.update((draft) => ({
      ...draft,
      days: draft.days.filter((_, index) => index !== place),
    }));
  }

  protected addExercise(place: number, exerciseId: string): void {
    const target = this.planDraftService.newExercise(exerciseId, this.kindOf(exerciseId));
    this.changeDay(place, (day) => ({ ...day, exercises: [...day.exercises, target] }));
  }

  protected removeExercise(place: number, exercisePlace: number): void {
    this.changeDay(place, (day) => ({
      ...day,
      exercises: day.exercises.filter((_, index) => index !== exercisePlace),
    }));
  }

  protected changeTarget(
    place: number,
    exercisePlace: number,
    change: { readonly field: keyof Omit<PlanExerciseDraft, 'exerciseId'>; readonly event: Event },
  ): void {
    const { value } = change.event.target as HTMLInputElement;
    this.changeDay(place, (day) => ({
      ...day,
      exercises: day.exercises.map((exercise, index) =>
        index === exercisePlace ? { ...exercise, [change.field]: value } : exercise,
      ),
    }));
  }

  protected targetIsWrong(exercise: PlanExerciseDraft): boolean {
    return !!this.errors().targets && !this.planDraftService.targetIsRight(exercise);
  }

  protected weighted(exerciseId: string): boolean {
    return this.kindOf(exerciseId) === 'WEIGHTED';
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const planId = this.planId();
    const plan = this.planDraftService.planOf(this.draft(), this.kindOf);
    const saving = planId
      ? this.gymService.changePlan(planId, plan)
      : this.gymService.addPlan(this.newPlanId, plan);
    this.sportSavingService.save(saving, () => {
      this.sportDialogService.close();
      const messageKey = planId ? 'sport.toast.saved' : 'sport.gym.plan.added';
      this.toastService.show({ messageKey });
    });
  }

  protected askToRemove(): void {
    const plan = this.gymService.planOf(this.planId());
    if (!plan) {
      return;
    }
    this.confirmService.ask({
      titleKey: 'sport.gym.plan.removeConfirm.title',
      textKey: 'sport.gym.plan.removeConfirm.text',
      params: { name: plan.name },
      cancelKey: 'app.cancel',
      confirmKey: 'sport.gym.plan.removeConfirm.ok',
      danger: true,
      onConfirm: () => this.remove(plan.id),
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.sportDialogService.close());
  }

  private remove(planId: string): void {
    this.sportSavingService.save(this.gymService.removePlan(planId), () => {
      this.sportDialogService.close();
      this.toastService.show({ messageKey: 'sport.gym.plan.removed' });
    });
  }

  private changeDay(place: number, change: (day: PlanDayDraft) => PlanDayDraft): void {
    this.draft.update((draft) => ({
      ...draft,
      days: draft.days.map((day, index) => (index === place ? change(day) : day)),
    }));
  }
}
