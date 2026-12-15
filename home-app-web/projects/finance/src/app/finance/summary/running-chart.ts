import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { MoneyService } from '../shared/money.service';
import { FinanceService } from '../data/finance.service';
import { ChartService, FEES_KIND_ID } from './chart.service';

const HEIGHT = 100;

@Component({
  selector: 'app-running-chart',
  imports: [TranslocoDirective],
  template: `
    <section class="chart-card" data-testid="running-chart" *transloco="let t">
      <h2>{{ t('finance.chart.running') }}</h2>
      <div class="chart-legend">
        <span><i class="dot spent"></i>{{ t('finance.chart.now') }}</span>
        @if (hasPrevious()) {
          <span><i class="dot earlier"></i>{{ t('finance.chart.before') }}</span>
        }
        @if (feesKind(); as fees) {
          <label class="chart-switch">
            <input
              type="checkbox"
              data-testid="without-fees"
              [checked]="chartService.withoutFees()"
              (change)="chartService.withoutFees.set($any($event.target).checked)"
            />
            {{ t('finance.chart.without', { name: fees.name }) }}
          </label>
        }
      </div>
      <div class="plot">
        @for (tick of [1, 0.5, 0]; track tick) {
          <span class="tick" [style.bottom.%]="tick * 100">{{ axisText(tick) }}</span>
        }
        <div
          class="running"
          tabindex="0"
          role="slider"
          aria-valuemin="1"
          [attr.aria-label]="t('finance.chart.running')"
          [attr.aria-valuemax]="days().length"
          [attr.aria-valuenow]="(pointed() ?? 0) + 1"
          [attr.aria-valuetext]="pointedText()"
          (pointermove)="pointAt($event)"
          (pointerdown)="pointAt($event)"
          (pointerleave)="pointed.set(null)"
          (blur)="pointed.set(null)"
          (keydown.arrowleft)="move($event, -1)"
          (keydown.arrowright)="move($event, 1)"
        >
          <svg
            [attr.viewBox]="'0 0 ' + (days().length - 1 || 1) + ' 100'"
            preserveAspectRatio="none"
            aria-hidden="true"
          >
            <polyline class="earlier" [attr.points]="previousLine()" />
            <polyline class="spent" [attr.points]="currentLine()" />
          </svg>
          @if (pointedDay(); as day) {
            <span class="crosshair" [style.left.%]="day.left"></span>
            @if (day.previous !== null) {
              <i
                class="mark earlier"
                [style.left.%]="day.left"
                [style.bottom.%]="day.previousAt"
              ></i>
            }
            @if (day.current !== null) {
              <i class="mark spent" [style.left.%]="day.left" [style.bottom.%]="day.currentAt"></i>
            }
            <span class="chart-tip" [class.left]="day.left > 50" [style.left.%]="day.left">
              @if (day.date) {
                <strong>{{ localFormatService.longDate(day.date) }}</strong>
              }
              @if (day.current !== null) {
                <span><i class="dot spent"></i>{{ moneyService.text(day.current) }}</span>
              }
              @if (day.previous !== null) {
                <span><i class="dot earlier"></i>{{ moneyService.text(day.previous) }}</span>
              }
            </span>
          }
        </div>
        <div class="day-labels" aria-hidden="true">
          <span>{{ firstDay() }}</span>
          <span>{{ lastDay() }}</span>
        </div>
      </div>
    </section>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RunningChart {
  protected readonly chartService = inject(ChartService);
  private readonly financeService = inject(FinanceService);
  protected readonly feesKind = computed(() => this.financeService.kindOf(FEES_KIND_ID));
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly moneyService = inject(MoneyService);

  protected readonly days = this.chartService.runningDays;
  protected readonly pointed = signal<number | null>(null);
  protected readonly hasPrevious = computed(() =>
    this.days().some(({ previous }) => previous !== null),
  );
  private readonly scale = computed(() => {
    const amounts = this.days().flatMap(({ current, previous }) => [current ?? 0, previous ?? 0]);
    return this.chartService.scaleOf(amounts);
  });
  protected readonly currentLine = computed(() =>
    this.lineOf(this.days().map(({ current }) => current)),
  );
  protected readonly previousLine = computed(() =>
    this.lineOf(this.days().map(({ previous }) => previous)),
  );
  protected readonly pointedDay = computed(() => {
    const index = this.pointed();
    const day = index === null ? undefined : this.days()[index];
    return index === null || !day
      ? null
      : {
          ...day,
          left: (100 * index) / (this.days().length - 1 || 1),
          currentAt: this.heightOf(day.current ?? 0),
          previousAt: this.heightOf(day.previous ?? 0),
        };
  });
  protected readonly pointedText = computed(() => {
    const day = this.pointedDay();
    const date = day?.date ? this.localFormatService.longDate(day.date) : '';
    const amount = this.moneyService.text(day?.current ?? 0);
    return day ? `${date} ${amount}` : '';
  });
  private readonly dates = computed(() =>
    this.days().flatMap(({ date }) => (date === null ? [] : [date])),
  );
  protected readonly firstDay = computed(() => this.shortDate(this.dates()[0]));
  protected readonly lastDay = computed(() =>
    this.shortDate(this.dates()[this.dates().length - 1]),
  );

  protected axisText(tick: number): string {
    return this.localFormatService.number((tick * this.scale()) / 100);
  }

  protected pointAt(event: PointerEvent): void {
    const { left, width } = (event.currentTarget as HTMLElement).getBoundingClientRect();
    const position = (event.clientX - left) / width;
    this.point(Math.round(position * (this.days().length - 1)));
  }

  protected move(event: Event, change: number): void {
    event.preventDefault();
    this.point((this.pointed() ?? 0) + change);
  }

  private point(index: number): void {
    this.pointed.set(Math.min(this.days().length - 1, Math.max(0, index)));
  }

  private lineOf(amounts: readonly (number | null)[]): string {
    return amounts
      .flatMap((amount, index) =>
        amount === null ? [] : [`${index},${HEIGHT - this.heightOf(amount)}`],
      )
      .join(' ');
  }

  private heightOf(amount: number): number {
    return (HEIGHT * Math.max(0, amount)) / this.scale();
  }

  private shortDate(date: string): string {
    const [, month, day] = date.split('-').map(Number);
    return `${day} ${this.localFormatService.shortMonthName(month)}`;
  }
}
