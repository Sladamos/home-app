import { Injectable, inject } from '@angular/core';
import { ClockService } from '@home-app/shell';

export interface MonthlyRhythm {
  readonly startDate: string;
  readonly dayOfMonth: number;
}

@Injectable({ providedIn: 'root' })
export class RecurringDateService {
  private readonly clockService = inject(ClockService);

  firstSince(month: string, rhythm: MonthlyRhythm): string {
    const date = this.dateIn(month, 0, rhythm.dayOfMonth);
    return date < rhythm.startDate ? this.dateIn(month, 1, rhythm.dayOfMonth) : date;
  }

  dueUntilToday(nextDate: string, dayOfMonth: number): number {
    const today = this.clockService.today();
    let months = 0;
    while (this.dateIn(nextDate, months, dayOfMonth) <= today) {
      months += 1;
    }
    return months;
  }

  private dateIn(date: string, shift: number, dayOfMonth: number): string {
    const [year, month] = date.split('-').map(Number);
    const first = new Date(year, month - 1 + shift, 1);
    const shownYear = first.getFullYear();
    const shownMonth = first.getMonth() + 1;
    const lastDay = new Date(shownYear, shownMonth, 0).getDate();
    const texts = [shownMonth, Math.min(dayOfMonth, lastDay)].map((value) =>
      String(value).padStart(2, '0'),
    );
    return [shownYear, ...texts].join('-');
  }
}
