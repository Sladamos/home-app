import { Injectable, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';

/** Dates, money and plural words the trips pages write. */
@Injectable({ providedIn: 'root' })
export class TripsTextService {
  private readonly localFormatService = inject(LocalFormatService);
  private readonly translocoService = inject(TranslocoService);

  when(startsOn: string | undefined, endsOn: string | undefined): string {
    if (!startsOn) {
      return this.translocoService.translate('trips.when.someday');
    }
    const last = endsOn ?? startsOn;
    if (last === startsOn) {
      return this.localFormatService.weekdayAndDay(startsOn, 'long') + ' ' + startsOn.slice(0, 4);
    }
    const days = this.daysBetween(startsOn, last) + 1;
    const length = this.plural('trips.when.days', days);
    const sameYear = startsOn.slice(0, 4) === last.slice(0, 4);
    const first = sameYear
      ? this.localFormatService.dayAndLongMonth(startsOn)
      : this.localFormatService.longDate(startsOn);
    return `${first} – ${this.localFormatService.longDate(last)} · ${length}`;
  }

  dayTitle(day: string): string {
    const text = this.localFormatService.weekdayAndDay(day, 'long');
    return text.charAt(0).toLocaleUpperCase() + text.slice(1);
  }

  dayChip(day: string): string {
    return this.localFormatService.weekdayAndDay(day, 'short');
  }

  shortDay(day: string): string {
    return this.localFormatService.dayAndMonth(day);
  }

  time(time: string | undefined): string {
    return time ? time.slice(0, 5) : '';
  }

  zloty(grosze: number): string {
    const whole = grosze % 100 === 0;
    const amount = this.localFormatService.number(grosze / 100, whole ? 0 : 2);
    return this.translocoService.translate('trips.money.zloty', { amount });
  }

  money(hundredths: number, currency: string): string {
    if (currency === 'PLN') {
      return this.zloty(hundredths);
    }
    const whole = hundredths % 100 === 0;
    return `${this.localFormatService.number(hundredths / 100, whole ? 0 : 2)} ${currency}`;
  }

  rate(rate: number): string {
    const digits = rate >= 1 ? 2 : 4;
    return this.localFormatService.number(rate, Number.isInteger(rate * 100) ? 2 : digits);
  }

  hundredthsToType(hundredths: number | undefined): string {
    if (hundredths === undefined) {
      return '';
    }
    const whole = hundredths % 100 === 0;
    return this.localFormatService.number(hundredths / 100, whole ? 0 : 2).replace(/\s/g, '');
  }

  /** Reads 12, 12,5 or 12.50 as hundredths; anything else is null. */
  typedHundredths(typed: string): number | null {
    const text = typed.replace(/\s/g, '').replace(',', '.');
    if (!/^\d+(\.\d{1,2})?$/.test(text)) {
      return null;
    }
    return Math.round(Number(text) * 100);
  }

  plural(baseKey: string, count: number): string {
    return this.translocoService.translate(this.localFormatService.pluralKey(baseKey, count), {
      count,
    });
  }

  daysBetween(first: string, last: string): number {
    const from = new Date(`${first}T12:00:00`).getTime();
    const to = new Date(`${last}T12:00:00`).getTime();
    return Math.round((to - from) / 86_400_000);
  }
}
