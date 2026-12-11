import { Injectable, inject } from '@angular/core';
import { LanguageService } from '@home-app/shell';

const LOCALES = { pl: 'pl-PL', en: 'en-GB' } as const;
const AMOUNT = /^\d{1,9}([.,]\d{1,2})?$/;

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
    const compact = text.replace(/\s/g, '');
    return AMOUNT.test(compact) ? Math.round(Number(compact.replace(',', '.')) * 100) : null;
  }
}
