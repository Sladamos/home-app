import { Injectable, inject, signal } from '@angular/core';
import { CalendarDayService } from '../dates/calendar-day.service';
import { TodayService } from '../dates/today.service';

@Injectable({ providedIn: 'root' })
export class CalendarMonthService {
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly todayService = inject(TodayService);
  private readonly shown = signal(this.todayService.today().slice(0, 7));

  readonly month = this.shown.asReadonly();

  showDay(day: string): void {
    this.shown.set(day.slice(0, 7));
  }

  shift(months: number): void {
    this.shown.update((month) => this.calendarDayService.shiftMonth(month, months));
  }
}
