import { Injectable, computed, inject, signal } from '@angular/core';
import { SpendingService } from '../data/spending.service';
import { Period, PeriodService } from '../period/period.service';
import { SpentKind, SummaryService } from './summary.service';

export interface KindSlice {
  readonly key: string;
  readonly color: string;
  readonly amount: number;
  readonly share: number;
  readonly start: number;
}

export interface KindRow extends SpentKind {
  readonly sliceKey: string;
  readonly color: string;
  readonly share: number;
}

export interface MonthSums {
  readonly period: Period;
  readonly year: number;
  readonly month: number;
  readonly income: number;
  readonly spent: number;
}

export const FEES_KIND_ID = '00000000-0000-4000-8000-000000000102';

export interface RunningDay {
  readonly date: string | null;
  readonly current: number | null;
  readonly previous: number | null;
}

const KIND_COLORS = [1, 2, 3, 4, 5].map((number) => `var(--chart-${number})`);
const REST_COLOR = 'var(--chart-rest)';
const REST = 'rest';
const SHOWN_MONTHS = 6;
const MONTHS_IN_YEAR = 12;
const SMALLEST_SCALE = 200;
const SCALE_STEPS = [1, 2, 4, 6, 8, 10];

@Injectable({ providedIn: 'root' })
export class ChartService {
  private readonly summaryService = inject(SummaryService);
  private readonly periodService = inject(PeriodService);
  private readonly spendingService = inject(SpendingService);

  readonly kindRows = computed<KindRow[]>(() => {
    const rows = this.summaryService.spentByKind();
    const spent = rows.reduce((sum, { amount }) => sum + amount, 0);
    return rows.map((row, index) => ({
      ...row,
      sliceKey: index < KIND_COLORS.length ? row.kind.id : REST,
      color: KIND_COLORS[index] ?? REST_COLOR,
      share: (100 * row.amount) / spent,
    }));
  });
  readonly kindSlices = computed<KindSlice[]>(() => {
    const rows = this.kindRows();
    const keys = [...new Set(rows.map((row) => row.sliceKey))];
    return keys.map((key) => {
      const own = rows.filter((row) => row.sliceKey === key);
      const earlier = rows.slice(0, rows.indexOf(own[0]));
      return {
        key,
        color: own[0].color,
        amount: own.reduce((sum, row) => sum + row.amount, 0),
        share: own.reduce((sum, row) => sum + row.share, 0),
        start: earlier.reduce((sum, row) => sum + row.share, 0),
      };
    });
  });
  readonly months = computed<MonthSums[]>(() => {
    const { unit, to } = this.periodService.current();
    const { today } = this.periodService;
    const count = unit === 'YEAR' ? MONTHS_IN_YEAR : SHOWN_MONTHS;
    const lastDay = unit !== 'YEAR' && today < to ? today : to;
    const periods: Period[] = [this.periodService.containing('MONTH', lastDay)];
    while (periods.length < count) {
      periods.unshift(this.periodService.before(periods[0]));
    }
    return periods.map((period) => {
      const [year, month] = period.from.split('-').map(Number);
      const { income, spent } = this.summaryService.sumsIn(period);
      return { period, year, month, income, spent };
    });
  });
  readonly withoutFees = signal(false);
  readonly runningDays = computed<RunningDay[]>(() => {
    const current = this.periodService.current();
    const previous = this.periodService.before(current);
    const days = this.periodService.daysOf(current);
    const currentSums = this.runningSums(current);
    const previousSums = this.runningSums(previous);
    const previousVisible = previousSums.some((sum) => sum > 0);
    const knownDays = this.knownDays(current);
    return Array.from({ length: Math.max(days.length, previousSums.length) }, (_, index) => ({
      date: days[index] ?? null,
      current: index < knownDays ? currentSums[index] : null,
      previous: previousVisible ? (previousSums[index] ?? null) : null,
    }));
  });

  scaleOf(amounts: readonly number[]): number {
    const biggest = Math.max(SMALLEST_SCALE, ...amounts);
    const unit = 10 ** Math.floor(Math.log10(biggest));
    const step = SCALE_STEPS.find((candidate) => candidate * unit >= biggest) ?? 10;
    return step * unit;
  }

  private knownDays(period: Period): number {
    const { today } = this.periodService;
    const days = this.periodService.daysOf(period);
    const lastExpense = this.summaryService
      .operationsIn(period)
      .filter((operation) => this.spendingService.isSpending(operation))
      .reduce((latest, { date }) => (date > latest ? date : latest), '');
    const lastKnown = lastExpense > today ? lastExpense : today;
    return days.filter((day) => day <= lastKnown).length;
  }

  private runningSums(period: Period): number[] {
    const expenses = this.summaryService
      .operationsIn(period)
      .filter((operation) => this.spendingService.isSpending(operation));
    const spentOn = new Map<string, number>();
    const withoutFees = this.withoutFees();
    expenses.forEach((operation) => {
      const { date } = operation;
      const amount = this.spendingService
        .partsOf(operation)
        .filter((part) => !withoutFees || part.kindId !== FEES_KIND_ID)
        .reduce((sum, part) => sum + part.amount, 0);
      spentOn.set(date, (spentOn.get(date) ?? 0) + amount);
    });
    let sum = 0;
    return this.periodService.daysOf(period).map((day) => (sum += spentOn.get(day) ?? 0));
  }
}
