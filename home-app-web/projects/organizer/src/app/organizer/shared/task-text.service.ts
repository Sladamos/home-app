import { Injectable, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { Interval, Recurrence, Reminder, ScheduledTiming, TaskDue } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { CalendarDayService } from '../dates/calendar-day.service';
import { TodayService } from '../dates/today.service';

const NAMED_DAYS: Readonly<Record<number, string>> = {
  [-1]: 'organizer.when.yesterday',
  0: 'organizer.when.today',
  1: 'organizer.when.tomorrow',
  2: 'organizer.when.dayAfterTomorrow',
};

@Injectable({ providedIn: 'root' })
export class TaskTextService {
  private readonly translocoService = inject(TranslocoService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly todayService = inject(TodayService);
  private readonly organizerService = inject(OrganizerService);

  day(date: string): string {
    const days = this.calendarDayService.daysBetween(this.todayService.today(), date);
    const named = NAMED_DAYS[days];
    const written = `${this.localFormatService.weekdayAndDay(date, 'short')}${this.yearOf(date)}`;
    return named ? this.text(named) : written;
  }

  fullDay(date: string): string {
    return `${this.localFormatService.weekdayAndDay(date, 'long')}${this.yearOf(date)}`;
  }

  due(due: TaskDue | null): string {
    return due ? this.withTime(this.day(due.date), due.time) : this.text('organizer.undated');
  }

  fullDue({ date, time }: TaskDue): string {
    return this.withTime(this.fullDay(date), time);
  }

  daysAgo(date: string): string {
    const count = this.calendarDayService.daysBetween(date, this.todayService.today());
    return count === 0
      ? this.text('organizer.when.today')
      : this.plural('organizer.daysAgo', count, { count });
  }

  recurrence({ recurrence, due, schedule }: ScheduledTiming): string {
    if (!recurrence) {
      return this.text('organizer.recurrence.once');
    }
    if (recurrence.kind === 'AFTER_DONE') {
      return this.text('organizer.recurrence.afterDone', { every: this.every(recurrence.every) });
    }
    const date = schedule?.date ?? due?.date;
    const dayOfMonth = schedule?.dayOfMonth ?? Number(due?.date.slice(-2));
    return date ? this.fixed(recurrence, date, dayOfMonth) : this.every(recurrence.every);
  }

  reminder({ due, reminder }: ScheduledTiming): string {
    if (!reminder) {
      return this.text('organizer.reminder.none');
    }
    const first = due ? this.reminderMoment(reminder, due) : this.reminderLead(reminder);
    if (!reminder.repeatEveryDays) {
      return first;
    }
    const every = this.every({ count: reminder.repeatEveryDays, unit: 'DAY' });
    return this.text('organizer.reminder.repeated', { first, every });
  }

  unit({ count, unit }: Interval): string {
    return this.plural(`organizer.unit.${unit}`, count, {});
  }

  private fixed({ every }: Recurrence, date: string, day: number): string {
    const interval = this.every(every);
    switch (every.unit) {
      case 'DAY':
        return interval;
      case 'WEEK':
        return this.text('organizer.recurrence.onWeekday', {
          every: interval,
          weekday: this.localFormatService.weekday(date),
        });
      case 'MONTH':
        return this.text('organizer.recurrence.onMonthDay', { every: interval, day });
      case 'YEAR':
        return this.text('organizer.recurrence.onDate', {
          every: interval,
          date: this.localFormatService.dayAndLongMonth(date),
        });
    }
  }

  private every({ count, unit }: Interval): string {
    return this.plural(`organizer.every.${unit}`, count, { count });
  }

  private reminderMoment({ before, repeatEveryDays }: Reminder, due: TaskDue): string {
    const day = this.calendarDayService.plus(due.date, { ...before, count: -before.count });
    const onTheDay = before.count === 0;
    const time = (onTheDay && due.time) || this.organizerService.settings().reminderHour;
    const past = day < this.todayService.today() && !repeatEveryDays;
    const key = past ? 'organizer.reminder.past' : 'organizer.reminder.at';
    return this.text(key, { when: this.day(day), time });
  }

  private reminderLead({ before }: Reminder): string {
    return before.count === 0
      ? this.text('organizer.reminder.onTheDay')
      : this.text('organizer.reminder.before', { count: before.count, unit: this.unit(before) });
  }

  private withTime(day: string, time: string): string {
    return time ? this.text('organizer.when.withTime', { day, time }) : day;
  }

  private yearOf(date: string): string {
    const year = date.slice(0, 4);
    return year === this.todayService.today().slice(0, 4) ? '' : ` ${year}`;
  }

  private plural(key: string, count: number, params: Record<string, number>): string {
    return this.text(this.localFormatService.pluralKey(key, count), params);
  }

  private text(key: string, params: Record<string, string | number> = {}): string {
    return this.translocoService.translate(key, params);
  }
}
