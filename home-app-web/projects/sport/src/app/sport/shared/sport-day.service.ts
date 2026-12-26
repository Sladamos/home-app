import { Injectable } from '@angular/core';

const DAY_MILLIS = 86_400_000;

@Injectable({ providedIn: 'root' })
export class SportDayService {
  addDays(isoDate: string, days: number): string {
    const date = this.dateOf(isoDate);
    date.setUTCDate(date.getUTCDate() + days);
    return date.toISOString().slice(0, 10);
  }

  weekStart(isoDate: string): string {
    const weekday = (this.dateOf(isoDate).getUTCDay() + 6) % 7;
    return this.addDays(isoDate, -weekday);
  }

  daysBetween(fromIsoDate: string, toIsoDate: string): number {
    const millis = this.dateOf(toIsoDate).getTime() - this.dateOf(fromIsoDate).getTime();
    return Math.round(millis / DAY_MILLIS);
  }

  private dateOf(isoDate: string): Date {
    return new Date(`${isoDate.slice(0, 10)}T00:00:00Z`);
  }
}
