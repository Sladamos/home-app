import { Injectable, inject } from '@angular/core';
import { LanguageService } from '@home-app/shell';

const LOCALES = { pl: 'pl-PL', en: 'en-GB' } as const;
const AMOUNT = /^\d{1,9}([.,]\d{1,2})?$/;
const PLUS = '+';
const BIGGEST_AMOUNT = 99_999_999_999;

@Injectable({ providedIn: 'root' })
export class MoneyService {
  private readonly languageService = inject(LanguageService);

  text(cents: number): string {
    return `${this.number(cents)}\u00a0zł`;
  }

  number(cents: number): string {
    const formatted = (Math.abs(cents) / 100).toLocaleString(
      LOCALES[this.languageService.current()],
      {
        minimumFractionDigits: 2,
        maximumFractionDigits: 2,
        useGrouping: true,
      },
    );
    return cents < 0 ? `−${formatted}` : formatted;
  }

  fieldText(cents: number): string {
    const text = (cents / 100).toFixed(2);
    return this.languageService.current() === 'pl' ? text.replace('.', ',') : text;
  }

  centsOf(text: string): number | null {
    const amounts = text.replace(/\s/g, '').split(PLUS);
    if (!amounts.every((amount) => AMOUNT.test(amount))) {
      return null;
    }
    const sum = amounts.reduce((cents, amount) => cents + this.centsOfOne(amount), 0);
    return sum <= BIGGEST_AMOUNT ? sum : null;
  }

  summedText(text: string): string {
    const sum = text.includes(PLUS) ? this.centsOf(text) : null;
    return sum === null ? text : this.fieldText(sum).replace(/[.,]00$/, '');
  }

  private centsOfOne(amount: string): number {
    return Math.round(Number(amount.replace(',', '.')) * 100);
  }
}
