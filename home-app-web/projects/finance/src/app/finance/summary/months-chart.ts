import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { PeriodService } from '../period/period.service';
import { MoneyService } from '../shared/money.service';
import { ChartService } from './chart.service';

@Component({
  selector: 'app-months-chart',
  imports: [TranslocoDirective],
  template: `
    <section class="chart-card" data-testid="months-chart" *transloco="let t">
      <h2>{{ t('finance.chart.months') }}</h2>
      <div class="chart-legend">
        <span><i class="dot income"></i>{{ t('finance.stat.income') }}</span>
        <span><i class="dot spent"></i>{{ t('finance.stat.spent') }}</span>
      </div>
      <div class="plot">
        @for (tick of [1, 0.5, 0]; track tick) {
          <span class="tick" [style.bottom.%]="tick * 100">{{ axisText(tick) }}</span>
        }
        <div class="months">
          @for (column of columns(); track column.period.from) {
            <button
              type="button"
              data-testid="month"
              [attr.aria-label]="
                column.title +
                ': ' +
                t('finance.stat.income') +
                ' ' +
                moneyService.text(column.income) +
                ', ' +
                t('finance.stat.spent') +
                ' ' +
                moneyService.text(column.spent)
              "
              (click)="periodService.choose(column.period)"
            >
              <span class="bar income" [style.height.%]="column.incomeHeight"></span>
              <span class="bar spent" [style.height.%]="column.spentHeight"></span>
              <span class="label" [class.now]="column.inPeriod">{{ column.label }}</span>
              <span class="chart-tip">
                <strong>{{ column.title }}</strong>
                <span><i class="dot income"></i>{{ moneyService.text(column.income) }}</span>
                <span><i class="dot spent"></i>{{ moneyService.text(column.spent) }}</span>
              </span>
            </button>
          }
        </div>
      </div>
    </section>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MonthsChart {
  private readonly chartService = inject(ChartService);
  private readonly localFormatService = inject(LocalFormatService);
  protected readonly periodService = inject(PeriodService);
  protected readonly moneyService = inject(MoneyService);

  private readonly scale = computed(() => {
    const amounts = this.chartService.months().flatMap(({ income, spent }) => [income, spent]);
    return this.chartService.scaleOf(amounts);
  });
  protected readonly columns = computed(() =>
    this.chartService.months().map((month) => ({
      ...month,
      title: this.localFormatService.monthTitle(month.period.from.slice(0, 7)),
      label: this.localFormatService.shortMonthName(month.month),
      inPeriod: this.periodService.contains(month.period.from),
      incomeHeight: (100 * month.income) / this.scale(),
      spentHeight: (100 * Math.max(0, month.spent)) / this.scale(),
    })),
  );

  protected axisText(tick: number): string {
    return this.localFormatService.number((tick * this.scale()) / 100);
  }
}
