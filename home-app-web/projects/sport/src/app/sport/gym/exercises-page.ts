import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { Exercise } from '../data/sport-models';
import { BarChart } from '../shared/bar-chart';
import { ChartBar, ChartSeries } from '../shared/chart-models';
import { LineChart } from '../shared/line-chart';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportTextService } from '../shared/sport-text.service';
import { GymStatsService } from './gym-stats.service';
import { GymTextService } from './gym-text.service';
import { GymService } from './gym.service';

const BARS_SHOWN = 10;
const GRAMS_IN_KILOGRAM = 1000;

@Component({
  selector: 'app-exercises-page',
  imports: [BarChart, LineChart, TranslocoDirective],
  templateUrl: './exercises-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ExercisesPage {
  protected readonly gymService = inject(GymService);
  private readonly gymStatsService = inject(GymStatsService);
  protected readonly gymTextService = inject(GymTextService);
  protected readonly sportDialogService = inject(SportDialogService);
  protected readonly sportTextService = inject(SportTextService);
  protected readonly localFormatService = inject(LocalFormatService);
  private readonly translocoService = inject(TranslocoService);

  private readonly chosenId = signal<string | null>(null);

  protected readonly trained = computed(() =>
    this.gymService
      .exercises()
      .filter((exercise) => this.gymStatsService.recordOf(exercise.id, this.gymService.workouts())),
  );
  private readonly lastTrainedId = computed(
    () => this.gymService.workouts()[0]?.exercises[0]?.exerciseId ?? null,
  );
  protected readonly chosen = computed<Exercise | undefined>(() => {
    const trained = this.trained();
    const wanted = this.chosenId() ?? this.lastTrainedId();
    return trained.find((exercise) => exercise.id === wanted) ?? trained[0];
  });
  private readonly history = computed(() => {
    const chosen = this.chosen();
    return chosen ? this.gymStatsService.historyOf(chosen.id, this.gymService.workouts()) : [];
  });
  protected readonly weighted = computed(() =>
    this.history().some((entry) => entry.top.weightGrams > 0),
  );
  protected readonly progress = computed<readonly ChartSeries[]>(() => {
    const chosen = this.chosen();
    if (!chosen) {
      return [];
    }
    const weighted = this.weighted();
    const points = this.history().map((entry, index) => {
      const day = this.localFormatService.shortDate(entry.day);
      const set = this.gymTextService.set(entry.top, chosen.kind);
      return {
        x: index,
        y: weighted ? entry.oneRepMaxGrams / GRAMS_IN_KILOGRAM : entry.top.count,
        label: `${day}: ${set}`,
      };
    });
    return points.length > 1
      ? [{ name: chosen.name, colour: 'var(--gym)', points, dots: true }]
      : [];
  });
  protected readonly volumes = computed<readonly ChartBar[]>(() =>
    this.history()
      .slice(-BARS_SHOWN)
      .map((entry) => {
        const label = this.localFormatService.dayAndMonth(entry.day);
        const kilograms = this.translocoService.translate('sport.gym.kilograms', {
          weight: this.sportTextService.whole(entry.volumeKilograms),
        });
        return { label, value: entry.volumeKilograms, title: `${label}: ${kilograms}` };
      }),
  );
  protected readonly records = computed(() =>
    this.gymService.exercises().map((exercise) => ({
      exercise,
      record: this.gymStatsService.recordOf(exercise.id, this.gymService.workouts()),
    })),
  );

  protected readonly wholeLabel = (value: number): string => this.sportTextService.whole(value);
  protected readonly dayLabel = (index: number): string => {
    const entry = this.history()[index];
    return entry ? this.localFormatService.dayAndMonth(entry.day) : '';
  };

  protected choose(exercise: Exercise): void {
    this.chosenId.set(exercise.id);
  }

  protected oneRepMax(grams: number): string {
    return this.gymTextService.kilograms(Math.round(grams / 100) * 100);
  }

  protected estimate(weightGrams: number, count: number): number {
    return this.gymStatsService.oneRepMaxGrams({ count, weightGrams });
  }
}
