import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { ClockService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { Swim } from '../data/sport-models';
import { BarChart } from '../shared/bar-chart';
import { ChartBar, ChartSeries } from '../shared/chart-models';
import { LineChart } from '../shared/line-chart';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportTextService } from '../shared/sport-text.service';
import { SwimStatsService } from './swim-stats.service';
import { SwimService } from './swim.service';

@Component({
  selector: 'app-swim-page',
  imports: [BarChart, LineChart, TranslocoDirective],
  templateUrl: './swim-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SwimPage {
  protected readonly swimService = inject(SwimService);
  protected readonly swimStatsService = inject(SwimStatsService);
  protected readonly sportDialogService = inject(SportDialogService);
  protected readonly sportTextService = inject(SportTextService);
  protected readonly localFormatService = inject(LocalFormatService);
  private readonly translocoService = inject(TranslocoService);
  private readonly clockService = inject(ClockService);

  protected readonly year = this.clockService.today().slice(0, 4);
  protected readonly swims = this.swimService.swims;
  protected readonly ofYear = computed(() => this.swimStatsService.ofYear(this.swims(), this.year));
  protected readonly fastest = computed(() => this.swimStatsService.fastest(this.swims()));
  protected readonly longest = computed(() => this.swimStatsService.longest(this.swims()));
  protected readonly averageMetres = computed(() =>
    Math.round(this.swimStatsService.metres(this.swims()) / this.swims().length),
  );
  protected readonly averageSeconds = computed(
    () => this.swimStatsService.seconds(this.swims()) / this.swims().length,
  );

  protected readonly weeks = computed<readonly ChartBar[]>(() => {
    const weeks = this.swimStatsService.weeks(this.swims(), this.clockService.today());
    return weeks.map((week) => {
      const label = this.localFormatService.dayAndMonth(week.weekStart);
      const metres = this.translocoService.translate('sport.swim.metres', { count: week.metres });
      return { label, value: week.metres, title: `${label}: ${metres}` };
    });
  });

  protected readonly crawl = computed<readonly ChartSeries[]>(() => {
    const crawl = this.swimStatsService.frontCrawlOldestFirst(this.swims());
    const points = crawl.map((swim, index) => ({
      x: index,
      y: this.swimStatsService.pace(swim),
      label: `${this.localFormatService.shortDate(swim.day)}: ${this.pace(swim)}`,
    }));
    const name = this.translocoService.translate('sport.swim.crawlPace');
    return points.length > 1 ? [{ name, colour: 'var(--swim)', points, dots: true }] : [];
  });
  private readonly crawlDays = computed(() =>
    this.swimStatsService.frontCrawlOldestFirst(this.swims()).map((swim) => swim.day),
  );

  protected readonly metresLabel = (value: number): string => this.sportTextService.whole(value);
  protected readonly paceLabel = (value: number): string => this.sportTextService.clock(value);
  protected readonly crawlDayLabel = (index: number): string => {
    const day = this.crawlDays()[index];
    return day ? this.localFormatService.dayAndMonth(day) : '';
  };

  protected pace(swim: Swim): string {
    const pace = this.sportTextService.clock(this.swimStatsService.pace(swim));
    return this.translocoService.translate('sport.swim.perHundred', { pace });
  }
}
