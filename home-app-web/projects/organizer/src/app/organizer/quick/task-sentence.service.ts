import { Injectable, inject } from '@angular/core';
import {
  Interval,
  PeriodUnit,
  Recurrence,
  RecurrenceUnit,
  Reminder,
  RepeatUnit,
  Span,
  SpanUnit,
  TaskTiming,
} from '../data/organizer-models';
import { CalendarDayService } from '../dates/calendar-day.service';

export interface TaskSentence extends TaskTiming {
  readonly title: string;
}

export interface SentenceMoment {
  readonly day: string;
  readonly time: string;
}

interface Word {
  readonly raw: string;
  readonly plain: string;
}

interface Taken<T> {
  readonly value: T;
  readonly rest: readonly Word[];
}

interface TakenWithHour {
  readonly match: RegExpExecArray | null;
  readonly hour: string;
  readonly rest: readonly Word[];
}

interface FoundDay {
  readonly day: string;
  readonly byCalendar: boolean;
  readonly hour: string;
}

interface DayReader {
  readonly pattern: RegExp;
  readonly byCalendar: boolean;
  readonly day: (match: RegExpExecArray, today: string) => string | undefined;
}

interface FoundRecurrence extends Recurrence {
  readonly fixedOnlyWithDay: boolean;
  readonly dayOfMonth: number | null;
  readonly weekday: number | null;
  readonly hour: string;
}

const UNITS: readonly (readonly [PeriodUnit, string])[] = [
  ['DAY', 'dni|dzien|dnia|days?'],
  ['WEEK', 'tydzien|tygodnie|tygodni|tyg|weeks?'],
  ['MONTH', 'miesiac|miesiaca|miesiace|miesiecy|mies|months?'],
  ['YEAR', 'rok|roku|lata|lat|years?'],
];
const UNIT = UNITS.map(([, names]) => names).join('|');
const CLOCK_UNITS: readonly (readonly [RepeatUnit, string])[] = [
  ['MINUTE', 'minute|minuty|minut|minutes?|min'],
  ['HOUR', 'godzine|godziny|godzin|godz|hours?|h'],
];
const HOURS = CLOCK_UNITS[1][1];
const HALF_AN_HOUR = 'pol godziny|half an hour';
const NUMBERS: Readonly<Record<string, number>> = {
  a: 1,
  an: 1,
  one: 1,
  dwa: 2,
  dwie: 2,
  drugi: 2,
  two: 2,
  other: 2,
  trzy: 3,
  three: 3,
  cztery: 4,
  four: 4,
  piec: 5,
  five: 5,
  szesc: 6,
  six: 6,
  siedem: 7,
  seven: 7,
};
const NUMBER = `\\d{1,3}|${Object.keys(NUMBERS).join('|')}`;
const CLOCK_UNIT = CLOCK_UNITS.map(([, names]) => names).join('|');
const SPAN = `(?:(${NUMBER}) ?)?(${HALF_AN_HOUR}|${CLOCK_UNIT}|${UNIT})`;
const DAYS = UNITS[0][1];
const REPEAT = `(?:codziennie|daily|(?:co|every) (?:(${NUMBER}) ?)?(${HALF_AN_HOUR}|${CLOCK_UNIT}|${DAYS}))`;
const REMIND = '(?:przypomnij|przypominaj|remind me)';
const THEN = '(?:(?:i|a|potem|and|then) )*';
const ON_THE_DAY = '(?:w dniu|w dzien|on the day)(?: terminu)?';
const BEFORE = '(?:wczesniej|przed terminem|przed|before|earlier)';
const WEEKDAYS: readonly string[] = [
  'pn|pon|poniedzialek|poniedzialku|monday',
  'wt|wtorek|wtorku|tuesday',
  'sr|sroda|srode|srody|wednesday',
  'cz|czw|czwartek|czwartku|thursday',
  'pt|piatek|piatku|friday',
  'sb|sob|sobota|sobote|soboty|saturday',
  'nd|niedz|niedziela|niedziele|niedzieli|sunday',
];
const WEEKDAY = WEEKDAYS.join('|');
const MONTHS: readonly string[] = [
  'stycznia|january',
  'lutego|february',
  'marca|march',
  'kwietnia|april',
  'maja|may',
  'czerwca|june',
  'lipca|july',
  'sierpnia|august',
  'wrzesnia|september',
  'pazdziernika|october',
  'listopada|november',
  'grudnia|december',
];
const MONTH = MONTHS.join('|');
const HOUR = '[01]?\\d|2[0-3]';
const PART_OF_DAY = '(?: (rano|wieczorem|po poludniu|am|pm))?';
const AFTER_DONE = '(?: (od zrobienia|od wykonania|after done))?';
const QUIET_AT_NIGHT = / (?:nie w nocy|bez nocy|not at night) /;
const PREPOSITION = '(?:(?:w|we|na|do|on|by) )?';
const LONGEST_MONTH = 31;
const LONGEST_TITLE = 200;
const NOON = 12;

@Injectable({ providedIn: 'root' })
export class TaskSentenceService {
  private readonly calendarDayService = inject(CalendarDayService);

  private readonly dayReaders: readonly DayReader[] = [
    this.relativeDay('pojutrze|the day after tomorrow', 2),
    this.relativeDay('dzis|dzisiaj|today', 0),
    this.relativeDay('jutro|tomorrow', 1),
    {
      pattern: new RegExp(` (?:za|in) (?:(${NUMBER}) )?(${UNIT}) `),
      byCalendar: false,
      day: ([, count, unit], today) =>
        this.calendarDayService.plus(today, this.intervalOf(count, unit)),
    },
    {
      pattern: / (\d{4})-(\d{1,2})-(\d{1,2}) /,
      byCalendar: true,
      day: ([, year, month, day]) =>
        this.calendarDayService.existing(Number(year), Number(month), Number(day)),
    },
    {
      pattern: new RegExp(` ${PREPOSITION}(\\d{1,2}) (${MONTH})(?: (\\d{4}))? `),
      byCalendar: true,
      day: ([, day, month, year], today) =>
        this.writtenDay([Number(day), this.placeOf(MONTHS, month) + 1, Number(year)], today),
    },
    {
      pattern: new RegExp(` ${PREPOSITION}(\\d{1,2})[./](\\d{1,2})(?:[./](\\d{4}))? `),
      byCalendar: true,
      day: ([, day, month, year], today) =>
        this.writtenDay([Number(day), Number(month), Number(year)], today),
    },
    {
      pattern: new RegExp(` ${PREPOSITION}(${WEEKDAY}) `),
      byCalendar: true,
      day: ([, weekday], today) => this.nextWeekday(this.placeOf(WEEKDAYS, weekday), today),
    },
  ];

  read(text: string, now: SentenceMoment): TaskSentence {
    const reminder = this.takeReminder(this.wordsOf(text));
    const repeated = this.takeRecurrence(reminder.rest);
    const day = this.takeDay(repeated.rest, now.day);
    const hour = this.takeHour(day.rest);
    const hourly = repeated.value?.every.unit === 'HOUR';
    const time = hour.value || day.value?.hour || repeated.value?.hour || (hourly ? now.time : '');
    const nextHour = hourly && hour.value ? this.dayOfHour(time, now) : undefined;
    const date =
      day.value?.day ?? nextHour ?? this.startOf(repeated.value, now) ?? this.dayOfHour(time, now);
    return {
      title: this.titleOf(hour.rest),
      due: date ? { date, time } : null,
      recurrence: this.recurrenceOf(repeated.value, day.value),
      reminder: reminder.value ?? (date ? this.onTheDay() : null),
    };
  }

  private takeReminder(words: readonly Word[]): Taken<Reminder | null> {
    const before = this.takeRepeated(words, `${REMIND} ${SPAN} ${BEFORE}`);
    if (before.value) {
      const [count, unit] = before.value.match.slice(1);
      const reminder = { before: this.spanOf(count, unit), every: before.value.every };
      return { value: reminder, rest: before.rest };
    }
    const onTheDay = this.takeRepeated(words, `${REMIND} ${ON_THE_DAY}`);
    if (onTheDay.value) {
      const reminder = { ...this.onTheDay(), every: onTheDay.value.every };
      return { value: reminder, rest: onTheDay.rest };
    }
    const { value: match, rest } = this.take(words, new RegExp(` ${REMIND} ${REPEAT} `));
    return { value: match && { ...this.onTheDay(), every: this.repeatOf(match) }, rest };
  }

  private takeRepeated(
    words: readonly Word[],
    pattern: string,
  ): Taken<{ match: RegExpExecArray; every: Span<RepeatUnit> | null } | null> {
    const repeated = this.take(words, new RegExp(` ${pattern} ${THEN}${REPEAT} `));
    if (repeated.value) {
      const value = { match: repeated.value, every: this.repeatOf(repeated.value) };
      return { value, rest: repeated.rest };
    }
    const { value: match, rest } = this.take(words, new RegExp(` ${pattern} `));
    return { value: match && { match, every: null }, rest };
  }

  private repeatOf(match: RegExpExecArray): Span<RepeatUnit> {
    const [count, unit] = match.slice(-2);
    return unit ? (this.spanOf(count, unit) as Span<RepeatUnit>) : { count: 1, unit: 'DAY' };
  }

  private spanOf(count: string | undefined, unitName: string): Span {
    if (new RegExp(`^(?:${HALF_AN_HOUR})$`).test(unitName)) {
      return { count: 30, unit: 'MINUTE' };
    }
    const units: readonly (readonly [SpanUnit, string])[] = [...CLOCK_UNITS, ...UNITS];
    return { count: this.countOf(count), unit: this.unitIn(units, unitName) };
  }

  private takeRecurrence(words: readonly Word[]): Taken<FoundRecurrence | null> {
    const daily = this.take(words, / (?:codziennie|daily|every day) /);
    if (daily.value) {
      const value = this.repeated('AFTER_DONE', { count: 1, unit: 'DAY' });
      return { value, rest: daily.rest };
    }
    const onWeekday = this.takeRecurringWeekday(words);
    if (onWeekday.value) {
      return onWeekday;
    }
    const onMonthDay = this.takeRecurringMonthDay(words);
    if (onMonthDay.value) {
      return onMonthDay;
    }
    const hourly = this.takeHourly(words);
    return hourly.value ? hourly : this.takeInterval(words);
  }

  private takeHourly(words: readonly Word[]): Taken<FoundRecurrence | null> {
    const pattern = new RegExp(` (?:co|every) (?:(${NUMBER}) ?)?(${HOURS})${AFTER_DONE} `);
    const { value: match, rest } = this.take(words, pattern);
    if (!match) {
      return { value: null, rest: words };
    }
    const [, count, , afterDone] = match;
    const every = { count: this.countOf(count), unit: 'HOUR' as const };
    const repeated = this.repeated(afterDone ? 'AFTER_DONE' : 'FIXED', every);
    const quiet = this.take(rest, QUIET_AT_NIGHT);
    if (!quiet.value) {
      return { value: repeated, rest };
    }
    return { value: { ...repeated, quietAtNight: true }, rest: quiet.rest };
  }

  private takeRecurringWeekday(words: readonly Word[]): Taken<FoundRecurrence | null> {
    const pattern = new RegExp(` (?:co|every) (?:(drugi|druga|other) )?(${WEEKDAY}) `);
    const { match, hour, rest } = this.takeWithHour(words, pattern);
    if (!match) {
      return { value: null, rest: words };
    }
    const [, other, name] = match;
    const repeated = this.repeated('FIXED', { count: other ? 2 : 1, unit: 'WEEK' });
    return { value: { ...repeated, weekday: this.placeOf(WEEKDAYS, name), hour }, rest };
  }

  private takeRecurringMonthDay(words: readonly Word[]): Taken<FoundRecurrence | null> {
    const pattern = new RegExp(
      ` (?:co|every) (?:(${NUMBER}) )?(miesiac|miesiace|miesiecy|months?) (?:on the )?(\\d{1,2})(?: dnia)? (?!(?:${MONTH}) )`,
    );
    const { value: match, rest } = this.take(words, pattern);
    const dayOfMonth = Number(match?.[3]);
    if (!match || dayOfMonth < 1 || dayOfMonth > LONGEST_MONTH) {
      return { value: null, rest: words };
    }
    const [, count, unit] = match;
    const repeated = this.repeated('FIXED', this.intervalOf(count, unit));
    return { value: { ...repeated, dayOfMonth }, rest };
  }

  private takeInterval(words: readonly Word[]): Taken<FoundRecurrence | null> {
    const pattern = new RegExp(` (?:co|every) (?:(${NUMBER}) )?(${UNIT})${AFTER_DONE} `);
    const { value: match, rest } = this.take(words, pattern);
    if (!match) {
      return { value: null, rest: words };
    }
    const [, count, unit, afterDone] = match;
    const every = this.intervalOf(count, unit);
    if (afterDone || every.unit === 'DAY') {
      return { value: this.repeated('AFTER_DONE', every), rest };
    }
    const value = { ...this.repeated('FIXED', every), fixedOnlyWithDay: every.count > 1 };
    return { value, rest };
  }

  private takeDay(words: readonly Word[], today: string): Taken<FoundDay | null> {
    for (const { pattern, byCalendar, day } of this.dayReaders) {
      const { match, hour, rest } = this.takeWithHour(words, pattern);
      const found = match && day(match, today);
      if (found) {
        return { value: { day: found, byCalendar, hour }, rest };
      }
    }
    return { value: null, rest: words };
  }

  private takeHour(words: readonly Word[]): Taken<string> {
    const patterns = [
      new RegExp(`(?: (?:o|od|at))? (${HOUR})[:.]([0-5]\\d)${PART_OF_DAY} `),
      new RegExp(` (?:o|at) (${HOUR})()${PART_OF_DAY} `),
      / (1[0-2]|[1-9])() ?(am|pm) /,
    ];
    for (const pattern of patterns) {
      const { value, rest } = this.take(words, pattern);
      if (value) {
        const [, hour, minutes, partOfDay = ''] = value;
        return { value: this.clockTime(hour, minutes, partOfDay), rest };
      }
    }
    return { value: '', rest: words };
  }

  private startOf(repeated: FoundRecurrence | null, now: SentenceMoment): string | undefined {
    if (!repeated) {
      return undefined;
    }
    if (repeated.weekday !== null) {
      return this.nextWeekday(repeated.weekday, now.day);
    }
    return repeated.dayOfMonth ? this.nextDayOfMonth(repeated.dayOfMonth, now.day) : now.day;
  }

  private dayOfHour(time: string, now: SentenceMoment): string | undefined {
    if (!time) {
      return undefined;
    }
    return this.calendarDayService.plusDays(now.day, time <= now.time ? 1 : 0);
  }

  private recurrenceOf(repeated: FoundRecurrence | null, day: FoundDay | null): Recurrence | null {
    if (!repeated) {
      return null;
    }
    const { kind, every, fixedOnlyWithDay, quietAtNight } = repeated;
    const withoutDay = fixedOnlyWithDay && !day?.byCalendar;
    return { kind: withoutDay ? 'AFTER_DONE' : kind, every, ...(quietAtNight && { quietAtNight }) };
  }

  private repeated(kind: Recurrence['kind'], every: Span<RecurrenceUnit>): FoundRecurrence {
    return { kind, every, fixedOnlyWithDay: false, dayOfMonth: null, weekday: null, hour: '' };
  }

  private relativeDay(names: string, days: number): DayReader {
    return {
      pattern: new RegExp(` (?:(?:na|do|by) )?(?:${names}) `),
      byCalendar: false,
      day: (_, today) => this.calendarDayService.plusDays(today, days),
    };
  }

  private takeWithHour(words: readonly Word[], pattern: RegExp): TakenWithHour {
    const withHour = this.take(words, this.followedByHour(pattern));
    if (withHour.value) {
      const hour = this.clockTime(withHour.value.at(-1) ?? '', '', '');
      return { match: withHour.value, hour, rest: withHour.rest };
    }
    const { value, rest } = this.take(words, pattern);
    return { match: value, hour: '', rest };
  }

  private followedByHour(pattern: RegExp): RegExp {
    return new RegExp(`${pattern.source}(${HOUR}) (?!(?:${UNIT}|${MONTH}) )`);
  }

  private nextWeekday(weekday: number, today: string): string {
    const days = (weekday - this.calendarDayService.daysSinceMonday(today) + 7) % 7 || 7;
    return this.calendarDayService.plusDays(today, days);
  }

  private nextDayOfMonth(day: number, today: string): string {
    let month = today.slice(0, 7);
    let found = this.dayIn(month, day);
    while (!found || found < today) {
      month = this.calendarDayService.shiftMonth(month, 1);
      found = this.dayIn(month, day);
    }
    return found;
  }

  private dayIn(month: string, day: number): string | undefined {
    const [year, monthNumber] = month.split('-').map(Number);
    return this.calendarDayService.existing(year, monthNumber, day);
  }

  private writtenDay(
    [day, month, year]: readonly [number, number, number],
    today: string,
  ): string | undefined {
    if (year) {
      return this.calendarDayService.existing(year, month, day);
    }
    const thisYear = Number(today.slice(0, 4));
    const found = this.calendarDayService.existing(thisYear, month, day);
    return found && found >= today
      ? found
      : this.calendarDayService.existing(thisYear + 1, month, day);
  }

  private clockTime(hour: string, minutes: string, partOfDay: string): string {
    const written = Number(hour);
    const afternoon = ['wieczorem', 'po poludniu', 'pm'].includes(partOfDay);
    const shifted = afternoon && written < NOON ? written + NOON : written;
    return `${String(shifted).padStart(2, '0')}:${minutes || '00'}`;
  }

  private intervalOf(count: string | undefined, unitName: string): Interval {
    return { count: this.countOf(count), unit: this.unitIn(UNITS, unitName) };
  }

  private countOf(written: string | undefined): number {
    const count = written ? (NUMBERS[written] ?? Number(written)) : 1;
    return Math.max(count, 1);
  }

  private unitIn<Unit extends SpanUnit>(
    units: readonly (readonly [Unit, string])[],
    name: string,
  ): Unit {
    const [unit] = units.find(([, names]) => new RegExp(`^(?:${names})$`).test(name)) ?? units[0];
    return unit;
  }

  private placeOf(names: readonly string[], name: string): number {
    return names.findIndex((known) => known.split('|').includes(name));
  }

  private onTheDay(): Reminder {
    return { before: { count: 0, unit: 'DAY' }, every: null };
  }

  private take(words: readonly Word[], pattern: RegExp): Taken<RegExpExecArray | null> {
    const text = ` ${words.map((word) => word.plain).join(' ')} `;
    const match = pattern.exec(text);
    if (!match) {
      return { value: null, rest: words };
    }
    const start = this.wordsIn(text.slice(0, match.index));
    const end = start + this.wordsIn(match[0]);
    return { value: match, rest: words.filter((_, index) => index < start || index >= end) };
  }

  private wordsIn(text: string): number {
    return text.split(' ').filter(Boolean).length;
  }

  private wordsOf(text: string): readonly Word[] {
    return text
      .split(/\s+/)
      .map((raw) => ({ raw, plain: this.plainOf(raw) }))
      .filter(({ raw }) => raw !== '');
  }

  private plainOf(raw: string): string {
    const plain = raw
      .toLowerCase()
      .replaceAll('ł', 'l')
      .normalize('NFD')
      .replace(/\p{Diacritic}/gu, '')
      .replace(/^[^\p{L}\p{N}]+|[^\p{L}\p{N}]+$/gu, '');
    return plain || '-';
  }

  private titleOf(words: readonly Word[]): string {
    const title = words
      .map((word) => word.raw)
      .join(' ')
      .replace(/^[\s,;–-]+|[\s,;–-]+$/gu, '')
      .slice(0, LONGEST_TITLE);
    return title.charAt(0).toLocaleUpperCase() + title.slice(1);
  }
}
