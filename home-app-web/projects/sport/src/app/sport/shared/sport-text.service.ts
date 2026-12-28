import { Injectable, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';

const MINUTE = 60;
const HOUR = 3600;
const CLOCK = /^(?:(\d{1,2}):)?(\d{1,3}):(\d{2})$/;
const MINUTES = /^\d{1,3}$/;
const KILOGRAMS = /^\d{1,3}(?:[.,]\d{1,3})?$/;
const GRAMS_IN_KILOGRAM = 1000;

@Injectable({ providedIn: 'root' })
export class SportTextService {
  private readonly localFormatService = inject(LocalFormatService);

  clock(seconds: number): string {
    const whole = Math.round(seconds);
    const hours = Math.floor(whole / HOUR);
    const minutes = Math.floor((whole % HOUR) / MINUTE);
    const rest = String(whole % MINUTE).padStart(2, '0');
    return hours ? `${hours}:${String(minutes).padStart(2, '0')}:${rest}` : `${minutes}:${rest}`;
  }

  readClock(text: string): number | null {
    const typed = text.trim();
    if (MINUTES.test(typed)) {
      return Number(typed) * MINUTE;
    }
    const parts = CLOCK.exec(typed);
    if (!parts) {
      return null;
    }
    const [, hours, minutes, seconds] = parts;
    if (Number(seconds) >= MINUTE || (hours !== undefined && Number(minutes) >= MINUTE)) {
      return null;
    }
    return Number(hours ?? 0) * HOUR + Number(minutes) * MINUTE + Number(seconds);
  }

  kilograms(grams: number): string {
    return this.localFormatService.number(grams / GRAMS_IN_KILOGRAM, 1);
  }

  kilogramsToType(grams: number): string {
    const kilograms = String(grams / GRAMS_IN_KILOGRAM);
    return this.localFormatService.number(1.5, 1).includes(',')
      ? kilograms.replace('.', ',')
      : kilograms;
  }

  readKilograms(text: string): number | null {
    const typed = text.trim();
    if (!KILOGRAMS.test(typed)) {
      return null;
    }
    return Math.round(Number(typed.replace(',', '.')) * GRAMS_IN_KILOGRAM);
  }

  kilometres(metres: number): string {
    return this.localFormatService.number(metres / 1000, 1);
  }

  whole(value: number): string {
    return this.localFormatService.number(value);
  }
}
