import { Injectable, inject } from '@angular/core';
import { OrganizerService } from '../data/organizer.service';
import { CalendarDayService } from '../dates/calendar-day.service';
import { TodayService } from '../dates/today.service';

export const HISTORY_PERIODS = ['MONTH', 'HALF_YEAR', 'YEAR', 'ALL'] as const;
export type HistoryPeriod = (typeof HISTORY_PERIODS)[number];

const MONTHS_IN_HALF_YEAR = 6;

@Injectable({ providedIn: 'root' })
export class HistoryPeriodService {
  private readonly organizerService = inject(OrganizerService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly todayService = inject(TodayService);

  startOf(period: HistoryPeriod): string {
    const today = this.todayService.today();
    switch (period) {
      case 'MONTH':
        return this.calendarDayService.plus(today, { count: -1, unit: 'MONTH' });
      case 'HALF_YEAR':
        return this.calendarDayService.plus(today, { count: -MONTHS_IN_HALF_YEAR, unit: 'MONTH' });
      case 'YEAR':
        return this.calendarDayService.plus(today, { count: -1, unit: 'YEAR' });
      case 'ALL':
        return this.calendarDayService.plusDays(today, 1);
    }
  }

  countBefore(day: string): number {
    return this.organizerService.history().filter(({ doneOn }) => doneOn < day).length;
  }
}
