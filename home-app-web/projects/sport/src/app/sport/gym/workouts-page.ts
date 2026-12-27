import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { ClockService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { Workout } from '../data/sport-models';
import { BarChart } from '../shared/bar-chart';
import { ChartBar } from '../shared/chart-models';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportTextService } from '../shared/sport-text.service';
import { GymStatsService } from './gym-stats.service';
import { GymService } from './gym.service';
import { PlanStartService } from './plan-start.service';

const MINUTE = 60;

@Component({
  selector: 'app-workouts-page',
  imports: [BarChart, TranslocoDirective],
  templateUrl: './workouts-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WorkoutsPage {
  protected readonly gymService = inject(GymService);
  protected readonly gymStatsService = inject(GymStatsService);
  protected readonly sportDialogService = inject(SportDialogService);
  protected readonly sportTextService = inject(SportTextService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly planStartService = inject(PlanStartService);
  private readonly translocoService = inject(TranslocoService);
  private readonly clockService = inject(ClockService);

  protected readonly workouts = this.gymService.workouts;
  protected readonly next = computed(() => this.planStartService.next());

  protected readonly weeks = computed<readonly ChartBar[]>(() => {
    const weeks = this.gymStatsService.weeks(this.workouts(), this.clockService.today());
    return weeks.map((week) => {
      const label = this.localFormatService.dayAndMonth(week.weekStart);
      const tonnes = this.translocoService.translate('sport.gym.tonnes', {
        value: this.localFormatService.number(week.tonnes, 1),
      });
      return { label, value: week.tonnes, title: `${label}: ${tonnes}` };
    });
  });

  protected readonly byName = computed(() => {
    const names = [...new Set(this.workouts().map((workout) => workout.name))];
    return names.map((name) => {
      const done = this.workouts().filter((workout) => workout.name === name);
      return { name, count: done.length, last: done[0] };
    });
  });

  protected readonly tonnesLabel = (value: number): string =>
    this.localFormatService.number(value, 1);

  protected exerciseNames(workout: Workout): string {
    return workout.exercises
      .map((exercise) => this.gymService.nameOf(exercise.exerciseId))
      .join(', ');
  }

  protected volume(workout: Workout): string | null {
    const kilograms = this.gymStatsService.volumeKilograms(workout);
    return kilograms ? this.sportTextService.whole(kilograms) : null;
  }

  protected minutes(workout: Workout): number | null {
    return workout.durationSeconds ? Math.round(workout.durationSeconds / MINUTE) : null;
  }

  protected repeat(last: Workout): void {
    const { name, durationSeconds, exercises } = last;
    this.sportDialogService.startWorkout({
      day: this.clockService.today(),
      name,
      durationSeconds,
      note: '',
      exercises,
    });
  }
}
