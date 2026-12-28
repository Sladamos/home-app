import { A11yModule } from '@angular/cdk/a11y';
import {
  CdkConnectedOverlay,
  CdkOverlayOrigin,
  ConnectedPosition,
  Overlay,
} from '@angular/cdk/overlay';
import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { AppIcon, DateField, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinanceService } from '../data/finance.service';
import {
  CalendarPeriod,
  PERIOD_UNITS,
  Period,
  PeriodService,
  PeriodUnit,
  RECENT_MONTHS,
} from './period.service';

type Translate = (key: string, params?: Record<string, string | number>) => string;

const ROMAN = ['I', 'II', 'III', 'IV'];
const POSITIONS: ConnectedPosition[] = [
  { originX: 'start', originY: 'bottom', overlayX: 'start', overlayY: 'top', offsetY: 8 },
];

@Component({
  selector: 'app-period-picker',
  imports: [
    A11yModule,
    AppIcon,
    CdkConnectedOverlay,
    CdkOverlayOrigin,
    DateField,
    TranslocoDirective,
  ],
  templateUrl: './period-picker.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PeriodPicker {
  protected readonly periodService = inject(PeriodService);
  private readonly financeService = inject(FinanceService);
  private readonly localFormatService = inject(LocalFormatService);

  protected readonly units = PERIOD_UNITS;
  protected readonly recentMonths = RECENT_MONTHS;
  protected readonly positions = POSITIONS;
  protected readonly closeOnScroll = inject(Overlay).scrollStrategies.close();
  protected readonly open = signal(false);
  protected readonly unit = signal<PeriodUnit>('MONTH');
  protected readonly year = signal(0);
  protected readonly from = signal('');
  protected readonly to = signal('');
  protected readonly currentYear = Number(this.periodService.today.slice(0, 4));
  private readonly firstDate = computed(
    () => this.financeService.operations().at(-1)?.date ?? this.periodService.today,
  );
  private readonly lastDate = computed(() => {
    const newest = this.financeService.operations().at(0)?.date ?? '';
    return newest > this.periodService.today ? newest : this.periodService.today;
  });
  protected readonly hasNext = computed(() => this.periodService.current().to < this.lastDate());
  private readonly firstYear = computed(() => Number(this.firstDate().slice(0, 4)));
  protected readonly hasPrevious = computed(
    () => this.firstDate() < this.periodService.current().from,
  );
  protected readonly wrongRange = computed(() => this.from() > this.to());
  protected readonly choices = computed<CalendarPeriod[]>(() => {
    const unit = this.unit();
    if (unit === 'RANGE' || unit === 'RECENT') {
      return [];
    }
    if (unit !== 'YEAR') {
      return this.periodService.inYear(unit, this.year());
    }
    const years = this.currentYear - this.firstYear() + 1;
    return Array.from({ length: years }, (_, index) => this.currentYear - index).flatMap((year) =>
      this.periodService.inYear('YEAR', year),
    );
  });

  protected toggle(): void {
    const { unit, from, to } = this.periodService.current();
    this.unit.set(unit);
    this.year.set(Number(from.slice(0, 4)));
    this.from.set(from);
    this.to.set(to > this.periodService.today ? this.periodService.today : to);
    this.open.update((open) => !open);
  }

  protected close(): void {
    this.open.set(false);
  }

  protected choose(period: Period): void {
    this.periodService.choose(period);
    this.close();
  }

  protected chooseRange(): void {
    if (!this.wrongRange()) {
      this.choose({ unit: 'RANGE', from: this.from(), to: this.to() });
    }
  }

  protected chooseRecent(months: number): void {
    this.choose(this.periodService.recent(months));
  }

  protected chosenRecent(months: number): boolean {
    const current = this.periodService.current();
    return (
      current.unit === 'RECENT' &&
      this.periodService.endsThisMonth(current) &&
      this.periodService.monthsOf(current) === months
    );
  }

  protected chosen(period: CalendarPeriod): boolean {
    const current = this.periodService.current();
    return current.unit === period.unit && current.from === period.from;
  }

  protected choiceLabel(period: CalendarPeriod, translate: Translate): string {
    if (period.unit === 'MONTH') {
      return this.localFormatService.monthName(period.number);
    }
    if (period.unit === 'YEAR') {
      return String(period.year);
    }
    return translate(`finance.period.short.${period.unit}`, this.numbersOf(period));
  }

  protected title(translate: Translate): string {
    const current = this.periodService.current();
    const { unit, from, to } = current;
    if (unit === 'RANGE') {
      return this.rangeTitle(from, to);
    }
    if (unit === 'RECENT') {
      return this.recentTitle(current, translate);
    }
    if (unit === 'MONTH') {
      return this.localFormatService.monthTitle(from.slice(0, 7));
    }
    const period = this.periodService.containing(unit, from);
    const label = this.choiceLabel(period, translate);
    return unit === 'YEAR' ? label : `${label} ${period.year}`;
  }

  protected onOverlayKeydown(event: KeyboardEvent): void {
    if (event.key === 'Escape') {
      event.preventDefault();
      event.stopPropagation();
      this.close();
    }
  }

  private numbersOf(period: CalendarPeriod): Record<string, string | number> {
    return { number: period.number, roman: ROMAN[period.number - 1] };
  }

  private recentTitle(period: Period, translate: Translate): string {
    if (this.periodService.endsThisMonth(period)) {
      const months = this.periodService.monthsOf(period);
      return translate('finance.period.recent', {
        months: translate(`finance.period.months.${months}`),
      });
    }
    const { from, to } = period;
    const end = this.localFormatService.monthTitle(to.slice(0, 7));
    const start =
      from.slice(0, 4) === to.slice(0, 4)
        ? this.localFormatService.monthName(Number(from.slice(5, 7)))
        : this.localFormatService.monthTitle(from.slice(0, 7));
    return `${start} – ${end}`;
  }

  private rangeTitle(from: string, to: string): string {
    const end = this.localFormatService.shortDate(to);
    if (from === to) {
      return end;
    }
    const sameYear = from.slice(0, 4) === to.slice(0, 4);
    const start = sameYear
      ? this.localFormatService.dayAndMonth(from)
      : this.localFormatService.shortDate(from);
    return `${start} – ${end}`;
  }
}
