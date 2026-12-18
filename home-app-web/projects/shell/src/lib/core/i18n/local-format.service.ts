import { Injectable, inject } from '@angular/core';
import { LanguageService } from './language.service';

const LOCALES = { pl: 'pl-PL', en: 'en-GB' } as const;
const NOON = 'T12:00:00';

@Injectable({ providedIn: 'root' })
export class LocalFormatService {
  private readonly languageService = inject(LanguageService);

  shortDate(isoDate: string): string {
    return this.dateOf(isoDate).toLocaleDateString(this.locale(), {
      day: 'numeric',
      month: 'short',
      year: 'numeric',
    });
  }

  dayAndMonth(isoDate: string): string {
    return this.dateOf(isoDate).toLocaleDateString(this.locale(), {
      day: 'numeric',
      month: 'short',
    });
  }

  time(isoDateTime: string): string {
    return new Date(isoDateTime).toLocaleTimeString(this.locale(), {
      hour: '2-digit',
      minute: '2-digit',
    });
  }

  longDate(isoDate: string): string {
    return this.dateOf(isoDate).toLocaleDateString(this.locale(), {
      day: 'numeric',
      month: 'long',
      year: 'numeric',
    });
  }

  weekdayAndDay(isoDate: string, weekday: 'long' | 'short'): string {
    return this.dateOf(isoDate).toLocaleDateString(this.locale(), {
      weekday,
      day: 'numeric',
      month: 'long',
    });
  }

  dayAndLongMonth(isoDate: string): string {
    return this.dateOf(isoDate).toLocaleDateString(this.locale(), {
      day: 'numeric',
      month: 'long',
    });
  }

  weekday(isoDate: string): string {
    return this.dateOf(isoDate).toLocaleDateString(this.locale(), { weekday: 'long' });
  }

  dateAndTime(isoDateTime: string): string {
    const date = new Date(isoDateTime).toLocaleDateString(this.locale(), {
      day: 'numeric',
      month: 'long',
      year: 'numeric',
    });
    return `${date}, ${this.time(isoDateTime)}`;
  }

  monthTitle(isoMonth: string): string {
    return this.dateOf(`${isoMonth}-01`).toLocaleDateString(this.locale(), {
      month: 'long',
      year: 'numeric',
    });
  }

  monthName(month: number): string {
    const name = new Date(2024, month - 1, 15).toLocaleDateString(this.locale(), { month: 'long' });
    return name.charAt(0).toLocaleUpperCase(this.locale()) + name.slice(1);
  }

  shortMonthName(month: number): string {
    return new Date(2024, month - 1, 15)
      .toLocaleDateString(this.locale(), { month: 'short' })
      .replace('.', '');
  }

  number(value: number, fractionDigits = 0): string {
    return value.toLocaleString(this.locale(), {
      minimumFractionDigits: fractionDigits,
      maximumFractionDigits: fractionDigits,
    });
  }

  weekdayNames(): string[] {
    const monday = this.dateOf('2024-01-01');
    return Array.from({ length: 7 }, (_, offset) => {
      const day = new Date(monday);
      day.setDate(monday.getDate() + offset);
      return day.toLocaleDateString(this.locale(), { weekday: 'short' });
    });
  }

  languageName(code: string): string {
    const name = new Intl.DisplayNames([this.locale()], { type: 'language' }).of(code) ?? code;
    return name.charAt(0).toLocaleUpperCase(this.locale()) + name.slice(1);
  }

  pluralKey(baseKey: string, count: number): string {
    const category = new Intl.PluralRules(this.locale()).select(count);
    return `${baseKey}.${category}`;
  }

  private locale(): string {
    return LOCALES[this.languageService.current()];
  }

  private dateOf(isoDate: string): Date {
    return new Date(`${isoDate}${NOON}`);
  }
}
