import { Injectable, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import {
  Interval,
  Recurrence,
  Reminder,
  ScheduledTiming,
  Span,
  TaskDue,
} from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { CalendarDayService } from '../dates/calendar-day.service';
import { ClockSpanService } from '../dates/clock-span.service';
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
  private readonly clockSpanService = inject(ClockSpanService);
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
    const often = this.often(recurrence, { due, schedule });
    return recurrence.quietAtNight
      ? this.text('organizer.recurrence.quietAtNight', { often })
      : often;
  }

  private often(
    recurrence: Recurrence,
    { due, schedule }: Pick<ScheduledTiming, 'due' | 'schedule'>,
  ): string {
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
    const when = this.when(reminder, due);
    return reminder.important ? this.text('organizer.reminder.important', { when }) : when;
  }

  private when(reminder: Reminder, due: TaskDue | null): string {
    const first = this.firstReminder(reminder, due);
    if (!reminder.every) {
      return first;
    }
    const every = this.every(reminder.every);
    return this.text('organizer.reminder.repeated', { first, every });
  }

  unit({ count, unit }: Span): string {
    return this.plural(`organizer.unit.${unit}`, count, {});
  }

  private fixed({ every }: Recurrence, date: string, day: number): string {
    const interval = this.every(every);
    switch (every.unit) {
      case 'HOUR':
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

  private every({ count, unit }: Span): string {
    return this.plural(`organizer.every.${unit}`, count, { count });
  }

  private firstReminder(reminder: Reminder, due: TaskDue | null): string {
    const waitsForHour = this.clockSpanService.isClock(reminder.before) && !due?.time;
    if (!due || waitsForHour) {
      return this.reminderLead(reminder);
    }
    const { date, time } = this.reminderMoment(reminder.before, due);
    const past = date < this.todayService.today() && !reminder.every;
    const key = past ? 'organizer.reminder.past' : 'organizer.reminder.at';
    return this.text(key, { when: this.day(date), time });
  }

  private reminderMoment(before: Span, due: TaskDue): TaskDue {
    if (this.clockSpanService.isClock(before)) {
      const minutes = this.clockSpanService.minutesOf(before);
      return this.calendarDayService.minutesBefore(due, minutes);
    }
    const { count, unit } = before as Interval;
    const date = this.calendarDayService.plus(due.date, { count: -count, unit });
    const onTheDay = count === 0;
    const time = (onTheDay && due.time) || this.organizerService.settings().reminderHour;
    return { date, time };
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
