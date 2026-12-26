import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ClockService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { BloodPressure } from '../data/sport-models';
import { ChartSeries } from '../shared/chart-models';
import { LineChart } from '../shared/line-chart';
import { SportDialogService } from '../shared/sport-dialog.service';
import { BloodPressureStatsService } from './blood-pressure-stats.service';
import { BloodPressureService } from './blood-pressure.service';
import { HealthRange, HealthRangeService } from './health-range.service';
import { RangeTabs } from './range-tabs';

@Component({
  selector: 'app-blood-pressure-page',
  imports: [LineChart, RangeTabs, TranslocoDirective],
  templateUrl: './blood-pressure-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BloodPressurePage {
  private readonly bloodPressureService = inject(BloodPressureService);
  private readonly bloodPressureStatsService = inject(BloodPressureStatsService);
  private readonly healthRangeService = inject(HealthRangeService);
  private readonly translocoService = inject(TranslocoService);
  private readonly clockService = inject(ClockService);
  protected readonly sportDialogService = inject(SportDialogService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly range = signal<HealthRange>('month');
  protected readonly last = computed(() => this.bloodPressureService.bloodPressures()[0]);
  protected readonly shown = computed(() => {
    const firstDay = this.healthRangeService.firstDayOf(this.range(), this.clockService.today());
    const readings = this.bloodPressureService.bloodPressures();
    return this.bloodPressureStatsService.since(readings, firstDay);
  });
  protected readonly newestFirst = computed(() => [...this.shown()].reverse());
  protected readonly average = computed(() => this.bloodPressureStatsService.average(this.shown()));
  protected readonly highest = computed(() => this.bloodPressureStatsService.highest(this.shown()));

  protected readonly series = computed<readonly ChartSeries[]>(() => {
    const shown = this.shown();
    if (shown.length < 2) {
      return [];
    }
    const pointsOf = (value: (reading: BloodPressure) => number) =>
      shown.map((reading) => ({
        x: new Date(reading.measuredAt).getTime(),
        y: value(reading),
        label: `${this.localFormatService.dateAndTime(reading.measuredAt)}: ${this.reading(reading)}`,
      }));
    return [
      {
        name: this.translocoService.translate('sport.bloodPressure.systolic'),
        colour: 'var(--series-1)',
        points: pointsOf((reading) => reading.systolic),
        dots: true,
      },
      {
        name: this.translocoService.translate('sport.bloodPressure.diastolic'),
        colour: 'var(--series-2)',
        points: pointsOf((reading) => reading.diastolic),
        dots: true,
      },
    ];
  });

  protected readonly pressureLabel = (value: number): string =>
    this.localFormatService.number(value);
  protected readonly dayLabel = (time: number): string => {
    const date = new Date(time);
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return this.localFormatService.dayAndMonth(`${date.getFullYear()}-${month}-${day}`);
  };

  protected reading(reading: Pick<BloodPressure, 'systolic' | 'diastolic'>): string {
    const { systolic, diastolic } = reading;
    return this.translocoService.translate('sport.bloodPressure.reading', { systolic, diastolic });
  }
}
