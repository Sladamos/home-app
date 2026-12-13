import { Injectable, computed, inject, signal } from '@angular/core';
import { ClockService } from '@home-app/shell';

export type CalendarUnit = 'MONTH' | 'QUARTER' | 'HALF_YEAR' | 'YEAR';
export type PeriodUnit = CalendarUnit | 'RANGE';

export interface Period {
  readonly unit: PeriodUnit;
  readonly from: string;
  readonly to: string;
}

export interface CalendarPeriod {
  readonly unit: CalendarUnit;
  readonly from: string;
  readonly to: string;
  readonly year: number;
  readonly number: number;
}

export const PERIOD_UNITS: readonly PeriodUnit[] = [
  'MONTH',
  'QUARTER',
  'HALF_YEAR',
  'YEAR',
  'RANGE',
];
const MONTHS_IN: Readonly<Record<CalendarUnit, number>> = {
  MONTH: 1,
  QUARTER: 3,
  HALF_YEAR: 6,
  YEAR: 12,
};

const DAY_IN_MILLISECONDS = 86_400_000;

@Injectable({ providedIn: 'root' })
export class PeriodService {
  readonly today = inject(ClockService).today();
  private readonly chosen = signal<Period>(this.containing('MONTH', this.today));

  readonly current = this.chosen.asReadonly();
  readonly hasNext = computed(() => this.current().to < this.today);

  choose(period: Period): void {
    this.chosen.set(period);
  }

  shift(delta: number): void {
    const { unit, from } = this.current();
    if (unit === 'RANGE') {
      return;
    }
    const [year, month] = from.split('-').map(Number);
    const shifted = new Date(year, month - 1 + delta * MONTHS_IN[unit], 1);
    this.choose(this.containing(unit, this.isoOf(shifted)));
  }

  contains(date: string): boolean {
    return this.includes(this.current(), date);
  }

  includes({ from, to }: Period, date: string): boolean {
    return from <= date && date <= to;
  }

  daysOf({ from, to }: Period): string[] {
    const [year, month, day] = from.split('-').map(Number);
    const count = Math.round((Date.parse(to) - Date.parse(from)) / DAY_IN_MILLISECONDS) + 1;
    return Array.from({ length: count }, (_, index) =>
      this.isoOf(new Date(year, month - 1, day + index)),
    );
  }

  before(period: Period): Period {
    const { unit, from, to } = period;
    const [year, month, day] = from.split('-').map(Number);
    if (unit !== 'RANGE') {
      const earlier = new Date(year, month - 1 - MONTHS_IN[unit], 1);
      return this.containing(unit, this.isoOf(earlier));
    }
    const days = Math.round((Date.parse(to) - Date.parse(from)) / DAY_IN_MILLISECONDS) + 1;
    return {
      unit,
      from: this.isoOf(new Date(year, month - 1, day - days)),
      to: this.isoOf(new Date(year, month - 1, day - 1)),
    };
  }

  containing(unit: CalendarUnit, date: string): CalendarPeriod {
    const [year, month] = date.split('-').map(Number);
    const number = Math.ceil(month / MONTHS_IN[unit]);
    return this.calendarPeriod(unit, year, number);
  }

  inYear(unit: CalendarUnit, year: number): CalendarPeriod[] {
    return Array.from({ length: 12 / MONTHS_IN[unit] }, (_, index) =>
      this.calendarPeriod(unit, year, index + 1),
    );
  }

  private calendarPeriod(unit: CalendarUnit, year: number, number: number): CalendarPeriod {
    const months = MONTHS_IN[unit];
    const firstDay = new Date(year, (number - 1) * months, 1);
    const lastDay = new Date(year, number * months, 0);
    return { unit, year, number, from: this.isoOf(firstDay), to: this.isoOf(lastDay) };
  }

  private isoOf(date: Date): string {
    const month = String(date.getMonth() + 1).padStart(2, '0');
    const day = String(date.getDate()).padStart(2, '0');
    return `${date.getFullYear()}-${month}-${day}`;
  }
}
