import { Injectable, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { Interval } from '../data/organizer-models';
import { CalendarDayService } from '../dates/calendar-day.service';
import { TodayService } from '../dates/today.service';
import { TaskTextService } from '../shared/task-text.service';
import { Warranty } from './warranty-models';

const MONTHS_WRITTEN_AS_DAYS = 1;
const MONTHS_IN_YEAR = 12;
const YEARS_WRITTEN_AS_MONTHS = 1;

@Injectable({ providedIn: 'root' })
export class WarrantyTextService {
  private readonly translocoService = inject(TranslocoService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly todayService = inject(TodayService);
  private readonly taskTextService = inject(TaskTextService);

  left(validUntil: string): string {
    const today = this.todayService.today();
    return validUntil < today ? this.over(validUntil, today) : this.remaining(today, validUntil);
  }

  reminder({ reminder }: Warranty): string {
    if (!reminder) {
      return this.text('organizer.reminder.none');
    }
    const { count } = reminder.before;
    const unit = this.taskTextService.unit(reminder.before);
    const day = this.localFormatService.longDate(reminder.day);
    return this.text('organizer.warranty.earlier', { count, unit, day });
  }

  count(count: number): string {
    const key = this.localFormatService.pluralKey('organizer.warranty.count', count);
    return this.text(key, { count });
  }

  private remaining(today: string, validUntil: string): string {
    const long = this.longInterval(today, validUntil);
    if (long) {
      const unit = this.taskTextService.unit(long);
      return this.text('organizer.warranty.stillFor', { count: long.count, unit });
    }
    const days = this.calendarDayService.daysBetween(today, validUntil);
    if (days <= 1) {
      const when = this.taskTextService.day(validUntil);
      return this.text('organizer.warranty.ends', { when });
    }
    const key = this.localFormatService.pluralKey('organizer.warranty.endsIn', days);
    return this.text(key, { count: days });
  }

  private over(validUntil: string, today: string): string {
    const long = this.longInterval(validUntil, today);
    const when = long
      ? this.text('organizer.warranty.ago', {
          count: long.count,
          unit: this.taskTextService.unit(long),
        })
      : this.taskTextService.daysAgo(validUntil);
    return this.text('organizer.warranty.ended', { when });
  }

  private longInterval(from: string, to: string): Interval | null {
    const months = this.calendarDayService.wholeMonthsBetween(from, to);
    const years = Math.floor(months / MONTHS_IN_YEAR);
    if (years > YEARS_WRITTEN_AS_MONTHS) {
      return { count: years, unit: 'YEAR' };
    }
    return months > MONTHS_WRITTEN_AS_DAYS ? { count: months, unit: 'MONTH' } : null;
  }

  private text(key: string, params: Record<string, string | number> = {}): string {
    return this.translocoService.translate(key, params);
  }
}
