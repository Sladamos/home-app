import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ClockService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { ChartSeries } from '../shared/chart-models';
import { LineChart } from '../shared/line-chart';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportTextService } from '../shared/sport-text.service';
import { HealthRange, HealthRangeService } from './health-range.service';
import { RangeTabs } from './range-tabs';
import { WeightStatsService } from './weight-stats.service';
import { WeightService } from './weight.service';

const DAY_MILLIS = 86_400_000;

@Component({
  selector: 'app-weight-page',
  imports: [LineChart, RangeTabs, TranslocoDirective],
  templateUrl: './weight-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WeightPage {
  private readonly weightService = inject(WeightService);
  private readonly weightStatsService = inject(WeightStatsService);
  private readonly healthRangeService = inject(HealthRangeService);
  private readonly translocoService = inject(TranslocoService);
  private readonly clockService = inject(ClockService);
  protected readonly sportDialogService = inject(SportDialogService);
  protected readonly sportTextService = inject(SportTextService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly range = signal<HealthRange>('quarter');
  protected readonly last = computed(() => this.weightService.weights()[0]);
  protected readonly shown = computed(() => {
    const firstDay = this.healthRangeService.firstDayOf(this.range(), this.clockService.today());
    return this.weightStatsService.since(this.weightService.weights(), firstDay);
  });
  protected readonly lightest = computed(() => this.weightStatsService.lightest(this.shown()));
  protected readonly heaviest = computed(() => this.weightStatsService.heaviest(this.shown()));
  protected readonly change = computed(() => {
    const shown = this.shown();
    const first = shown[0];
    const last = shown.at(-1);
    return first && last && shown.length > 1
      ? { grams: last.grams - first.grams, since: first.day }
      : null;
  });
  protected readonly rows = computed(() => this.weightStatsService.changes(this.shown()));

  protected readonly series = computed<readonly ChartSeries[]>(() => {
    const shown = this.shown();
    if (shown.length < 2) {
      return [];
    }
    const averages = this.weightStatsService.weekAverages(shown);
    const measured = shown.map((weight) => ({
      x: this.timeOf(weight.day),
      y: weight.grams / 1000,
      label: `${this.localFormatService.shortDate(weight.day)}: ${this.kilograms(weight.grams)}`,
    }));
    const averaged = shown.map((weight, index) => ({
      x: this.timeOf(weight.day),
      y: averages[index] / 1000,
      label: this.translocoService.translate('sport.weight.averageOf', {
        weight: this.kilograms(averages[index]),
      }),
    }));
    return [
      {
        name: this.translocoService.translate('sport.weight.measured'),
        colour: 'var(--weight)',
        points: measured,
        dots: true,
      },
      {
        name: this.translocoService.translate('sport.weight.weekAverage'),
        colour: 'var(--series-2)',
        points: averaged,
        dots: false,
      },
    ];
  });

  protected readonly kilogramsLabel = (value: number): string =>
    this.localFormatService.number(value, Number.isInteger(value) ? 0 : 1);
  protected readonly dayLabel = (time: number): string =>
    this.localFormatService.dayAndMonth(new Date(time).toISOString().slice(0, 10));

  protected kilograms(grams: number): string {
    const weight = this.sportTextService.kilograms(grams);
    return this.translocoService.translate('sport.weight.inKilograms', { weight });
  }

  protected signed(grams: number): string {
    const sign = grams > 0 ? '+' : grams < 0 ? '−' : '';
    return `${sign}${this.kilograms(Math.abs(grams))}`;
  }

  private timeOf(day: string): number {
    return Math.round(new Date(`${day}T00:00:00Z`).getTime() / DAY_MILLIS) * DAY_MILLIS;
  }
}
