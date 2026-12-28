import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ClockService, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { PlanDay, PlanExercise, TrainingPlan, WEEKDAYS } from '../data/sport-models';
import { SportDayService } from '../shared/sport-day.service';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportSavingService } from '../shared/sport-saving.service';
import { GymStatsService, Suggestion } from './gym-stats.service';
import { GymTextService } from './gym-text.service';
import { GymService } from './gym.service';
import { PlanStartService } from './plan-start.service';

@Component({
  selector: 'app-plan-page',
  imports: [TranslocoDirective],
  templateUrl: './plan-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PlanPage {
  protected readonly gymService = inject(GymService);
  private readonly gymStatsService = inject(GymStatsService);
  private readonly gymTextService = inject(GymTextService);
  private readonly sportDayService = inject(SportDayService);
  private readonly clockService = inject(ClockService);
  private readonly toastService = inject(ToastService);
  private readonly planStartService = inject(PlanStartService);
  protected readonly sportDialogService = inject(SportDialogService);
  protected readonly sportSavingService = inject(SportSavingService);
  protected readonly localFormatService = inject(LocalFormatService);

  private readonly today = this.clockService.today();
  private readonly chosenId = signal<string | null>(null);

  protected readonly plan = computed<TrainingPlan | undefined>(
    () =>
      this.gymService.planOf(this.chosenId()) ??
      this.gymService.activePlan() ??
      this.gymService.plans()[0],
  );
  protected readonly next = computed(() => {
    return this.plan()?.active ? this.planStartService.next() : null;
  });
  protected readonly doneCount = computed(
    () => this.plan()?.days.filter((day) => this.doneOf(day)).length ?? 0,
  );
  protected readonly streak = computed(() => {
    const plan = this.plan();
    return plan
      ? this.gymStatsService.fullWeeksInARow(plan, this.gymService.workouts(), this.today)
      : 0;
  });
  protected readonly ups = computed(
    () =>
      this.plan()
        ?.days.flatMap((day) => day.exercises)
        .filter((target) => this.suggestionOf(target).up).length ?? 0,
  );
  protected readonly week = computed(() => {
    const plan = this.plan();
    const weekStart = this.sportDayService.weekStart(this.today);
    return WEEKDAYS.map((weekday, index) => {
      const date = this.sportDayService.addDays(weekStart, index);
      const day = plan?.days.find((candidate) => candidate.weekday === weekday);
      return {
        weekday,
        date,
        day,
        done: !!day && !!this.doneOf(day),
        today: date === this.today,
      };
    });
  });
  protected readonly days = computed(() => {
    const plan = this.plan();
    if (!plan) {
      return [];
    }
    const ordered = [...plan.days].sort(
      (first, second) => WEEKDAYS.indexOf(first.weekday) - WEEKDAYS.indexOf(second.weekday),
    );
    return ordered.map((day) => ({
      day,
      done: this.doneOf(day),
      next: this.next()?.day === day,
      rows: day.exercises.map((target) => this.rowOf(target)),
    }));
  });

  protected choose(plan: TrainingPlan): void {
    this.chosenId.set(plan.id);
  }

  protected activate(plan: TrainingPlan): void {
    this.sportSavingService.save(this.gymService.activatePlan(plan.id), () =>
      this.toastService.show({
        messageKey: 'sport.gym.plan.activated',
        params: { name: plan.name },
      }),
    );
  }

  protected start(day: PlanDay): void {
    this.planStartService.start(day);
  }

  private rowOf(target: PlanExercise) {
    const kind = this.gymService.kindOf(target.exerciseId);
    const suggestion = this.suggestionOf(target);
    return {
      name: this.gymService.nameOf(target.exerciseId),
      target: this.gymTextService.target(target, kind),
      last: suggestion.last ? this.gymTextService.sets(suggestion.last.sets, kind) : null,
      nextTime: this.nextTimeOf(suggestion, kind === 'TIMED'),
      up: suggestion.up,
      upWeight:
        kind === 'WEIGHTED' && suggestion.up
          ? this.gymTextService.kilograms(target.weightStepGrams)
          : null,
    };
  }

  private nextTimeOf(suggestion: Suggestion, timed: boolean) {
    if (suggestion.last === null) {
      return null;
    }
    if (suggestion.weightGrams) {
      return { weight: this.gymTextService.kilograms(suggestion.weightGrams), count: null };
    }
    return { weight: null, count: `${suggestion.count}${timed ? '\u00a0s' : ''}` };
  }

  private suggestionOf(target: PlanExercise): Suggestion {
    return this.planStartService.suggestionOf(target);
  }

  private doneOf(day: PlanDay) {
    return this.gymStatsService.doneThisWeek(day, this.gymService.workouts(), this.today);
  }
}
