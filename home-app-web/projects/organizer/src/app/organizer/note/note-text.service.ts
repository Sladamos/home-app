import { Injectable, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { CalendarDayService } from '../dates/calendar-day.service';
import { TodayService } from '../dates/today.service';
import { TaskTextService } from '../shared/task-text.service';

const DAYS_IN_WEEK = 7;
const YEAR_LENGTH = 4;

@Injectable({ providedIn: 'root' })
export class NoteTextService {
  private readonly translocoService = inject(TranslocoService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly todayService = inject(TodayService);
  private readonly taskTextService = inject(TaskTextService);

  added(day: string): string {
    const today = this.todayService.today();
    const days = this.calendarDayService.daysBetween(day, today);
    if (days >= 0 && days < DAYS_IN_WEEK) {
      return this.taskTextService.daysAgo(day);
    }
    const thisYear = day.slice(0, YEAR_LENGTH) === today.slice(0, YEAR_LENGTH);
    return thisYear
      ? this.localFormatService.dayAndLongMonth(day)
      : this.localFormatService.longDate(day);
  }

  count(count: number): string {
    const key = this.localFormatService.pluralKey('organizer.note.count', count);
    return this.translocoService.translate(key, { count });
  }
}
