import { Injectable, inject } from '@angular/core';
import { ClockService } from '../clock.service';

type DayMonthYear = readonly [day: string, month: string, year?: string];

const FIRST_DAY = '1900-01-01';
const GAPS = /[\s./-]+/;

@Injectable({ providedIn: 'root' })
export class TypedDateService {
  private readonly clockService = inject(ClockService);

  read(text: string, lastDay: string): string | null {
    const days = this.partsOf(text.trim())
      .flatMap((parts) => this.daysOf(parts))
      .filter((day) => this.exists(day) && day >= FIRST_DAY && day <= lastDay);
    return days[0] ?? null;
  }

  write(isoDate: string): string {
    return isoDate.split('-').reverse().join('.');
  }

  private partsOf(text: string): readonly DayMonthYear[] {
    if (/^\d{4}-\d{1,2}-\d{1,2}$/.test(text)) {
      const [year, month, day] = text.split('-');
      return [[day, month, year]];
    }
    if (/^\d+$/.test(text)) {
      return this.partsOfDigits(text);
    }
    const [day, month, year, ...rest] = text.split(GAPS);
    const short = [day, month].every((part) => /^\d{1,2}$/.test(part ?? ''));
    const knownYear = !year || /^(\d{2}|\d{4})$/.test(year);
    return short && knownYear && !rest.length ? [[day, month, year]] : [];
  }

  private partsOfDigits(digits: string): readonly DayMonthYear[] {
    const dayFirst: DayMonthYear = [digits.slice(0, 2), digits.slice(2, 4), digits.slice(4)];
    switch (digits.length) {
      case 4:
      case 6:
        return [dayFirst];
      case 8:
        return [dayFirst, [digits.slice(6), digits.slice(4, 6), digits.slice(0, 4)]];
      default:
        return [];
    }
  }

  private daysOf([day, month, year]: DayMonthYear): readonly string[] {
    const inYear = (fullYear: string | number) =>
      `${fullYear}-${month.padStart(2, '0')}-${day.padStart(2, '0')}`;
    if (year) {
      return year.length === 2 ? [inYear(`20${year}`), inYear(`19${year}`)] : [inYear(year)];
    }
    const thisYear = Number(this.clockService.today().slice(0, 4));
    return [thisYear - 1, thisYear, thisYear + 1]
      .map(inYear)
      .filter((isoDate) => this.exists(isoDate))
      .sort((one, other) => this.distance(one) - this.distance(other));
  }

  private distance(isoDate: string): number {
    return Math.abs(Date.parse(isoDate) - Date.parse(this.clockService.today()));
  }

  private exists(isoDate: string): boolean {
    const date = new Date(`${isoDate}T00:00:00Z`);
    return !Number.isNaN(date.getTime()) && date.toISOString().startsWith(isoDate);
  }
}
