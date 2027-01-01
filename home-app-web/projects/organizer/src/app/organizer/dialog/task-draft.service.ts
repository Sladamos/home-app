import { Injectable, inject } from '@angular/core';
import {
  PeriodUnit,
  Recurrence,
  RecurrenceKind,
  RecurrenceUnit,
  Reminder,
  RepeatUnit,
  Span,
  SpanUnit,
  TaskDue,
} from '../data/organizer-models';
import { ClockSpanService } from '../dates/clock-span.service';
import { TodayService } from '../dates/today.service';
import { TaskStart } from './organizer-dialog.service';

export type DraftRecurrence = 'NONE' | RecurrenceKind;
export const DRAFT_REMINDERS = ['NONE', 'ON_THE_DAY', 'EARLIER'] as const;
export type DraftReminder = (typeof DRAFT_REMINDERS)[number];

export interface DraftInterval<Unit extends SpanUnit = PeriodUnit> {
  readonly count: string;
  readonly unit: Unit;
}

export interface TaskDraft {
  readonly title: string;
  readonly description: string;
  readonly dated: boolean;
  readonly date: string;
  readonly time: string;
  readonly recurrence: DraftRecurrence;
  readonly fixedEvery: DraftInterval<RecurrenceUnit>;
  readonly afterDoneEvery: DraftInterval<RecurrenceUnit>;
  readonly quietAtNight: boolean;
  readonly reminder: DraftReminder;
  readonly before: DraftInterval<SpanUnit>;
  readonly repeated: boolean;
  readonly repeat: DraftInterval<RepeatUnit>;
  readonly important: boolean;
}

export interface TaskDraftErrors {
  readonly title?: string;
  readonly due?: string;
  readonly recurrence?: string;
  readonly reminder?: string;
}

const MAX_COUNT = 999;
const MAX_REPEAT_DAYS = 365;
const MIN_REPEAT_MINUTES = 5;
const USUAL_REPEAT_MINUTES = 15;

@Injectable({ providedIn: 'root' })
export class TaskDraftService {
  private readonly todayService = inject(TodayService);
  private readonly clockSpanService = inject(ClockSpanService);

  empty(): TaskDraft {
    return {
      title: '',
      description: '',
      dated: true,
      date: this.todayService.today(),
      time: '',
      recurrence: 'NONE',
      fixedEvery: { count: '1', unit: 'MONTH' },
      afterDoneEvery: { count: '14', unit: 'DAY' },
      quietAtNight: false,
      reminder: 'ON_THE_DAY',
      before: { count: '2', unit: 'DAY' },
      repeated: false,
      repeat: { count: '1', unit: 'DAY' },
      important: false,
    };
  }

  draftOf({ title, description, due, recurrence, reminder }: TaskStart): TaskDraft {
    const empty = this.empty();
    const every = recurrence && this.written(recurrence.every);
    const before = reminder && reminder.before.count > 0 && this.written(reminder.before);
    return {
      ...empty,
      title,
      description,
      dated: !!due,
      date: due?.date ?? '',
      time: due?.time ?? '',
      recurrence: recurrence?.kind ?? 'NONE',
      ...(every && recurrence.kind === 'FIXED' && { fixedEvery: every }),
      ...(every && recurrence.kind === 'AFTER_DONE' && { afterDoneEvery: every }),
      quietAtNight: !!recurrence?.quietAtNight,
      reminder: this.reminderChoice(reminder, !!due || !!recurrence),
      ...(before && { before }),
      repeated: !!reminder?.every,
      ...(reminder?.every && { repeat: this.written(reminder.every) }),
      important: !!reminder?.important,
    };
  }

  startOf(draft: TaskDraft): TaskStart {
    const due = this.dueOf(draft);
    const recurrence = this.recurrenceOf(draft);
    const reminds = !!due || !!recurrence;
    return {
      title: draft.title.trim(),
      description: draft.description.trim(),
      due,
      recurrence,
      reminder: reminds ? this.reminderOf(draft) : null,
    };
  }

  withRepeat(draft: TaskDraft, repeat: DraftInterval<RepeatUnit>): TaskDraft {
    const becomesMinutes = repeat.unit === 'MINUTE' && draft.repeat.unit !== 'MINUTE';
    const tooOften = becomesMinutes && Number(repeat.count) < MIN_REPEAT_MINUTES;
    const count = tooOften ? String(USUAL_REPEAT_MINUTES) : repeat.count;
    return { ...draft, repeat: { ...repeat, count } };
  }

  errorsOf(draft: TaskDraft): TaskDraftErrors {
    const every = this.chosenEvery(draft);
    const badInterval = draft.recurrence !== 'NONE' && !this.isInterval(every);
    const hoursWithoutHour =
      draft.recurrence !== 'NONE' && every.unit === 'HOUR' && draft.dated && !draft.time;
    const recurrence = badInterval ? 'organizer.error.count' : 'organizer.error.hourOfTask';
    const reminder = this.reminderError(draft);
    return {
      ...(!draft.title.trim() && { title: 'organizer.error.title' }),
      ...(draft.dated && !draft.date && { due: 'organizer.error.date' }),
      ...((badInterval || hoursWithoutHour) && { recurrence }),
      ...(reminder && { reminder }),
    };
  }

  isInterval({ count }: DraftInterval<SpanUnit>): boolean {
    return this.isCount(count, MAX_COUNT);
  }

  private reminderError(draft: TaskDraft): string | null {
    const couldRemind = draft.dated || draft.recurrence !== 'NONE';
    if (!couldRemind || draft.reminder === 'NONE') {
      return null;
    }
    const beforeError = draft.reminder === 'EARLIER' ? this.beforeError(draft) : null;
    return beforeError ?? (draft.repeated ? this.repeatError(draft.repeat) : null);
  }

  private beforeError({ before, dated, time }: TaskDraft): string | null {
    if (!this.isInterval(before)) {
      return 'organizer.error.count';
    }
    const needsHour = this.clockSpanService.isClockUnit(before.unit) && dated && !time;
    return needsHour ? 'organizer.error.hourOfTask' : null;
  }

  private repeatError(repeat: DraftInterval<RepeatUnit>): string | null {
    if (repeat.unit === 'DAY') {
      return this.isCount(repeat.count, MAX_REPEAT_DAYS) ? null : 'organizer.error.repeat';
    }
    if (!this.isInterval(repeat)) {
      return 'organizer.error.count';
    }
    const tooOften = repeat.unit === 'MINUTE' && Number(repeat.count) < MIN_REPEAT_MINUTES;
    return tooOften ? 'organizer.error.tooOften' : null;
  }

  private dueOf({ dated, date, time }: TaskDraft): TaskDue | null {
    return dated && date ? { date, time } : null;
  }

  private recurrenceOf(draft: TaskDraft): Recurrence | null {
    if (draft.recurrence === 'NONE') {
      return null;
    }
    const every = this.intervalOf(this.chosenEvery(draft));
    const quiet = draft.quietAtNight && every.unit === 'HOUR' && { quietAtNight: true };
    return { kind: draft.recurrence, every, ...quiet };
  }

  chosenEvery({
    recurrence,
    fixedEvery,
    afterDoneEvery,
  }: TaskDraft): DraftInterval<RecurrenceUnit> {
    return recurrence === 'FIXED' ? fixedEvery : afterDoneEvery;
  }

  private reminderOf({
    reminder,
    before,
    repeated,
    repeat,
    important,
  }: TaskDraft): Reminder | null {
    if (reminder === 'NONE') {
      return null;
    }
    return {
      before: reminder === 'EARLIER' ? this.intervalOf(before) : { count: 0, unit: 'DAY' },
      every: repeated ? this.intervalOf(repeat) : null,
      ...(important && { important }),
    };
  }

  private reminderChoice(reminder: Reminder | null, couldRemind: boolean): DraftReminder {
    if (!reminder) {
      return couldRemind ? 'NONE' : this.empty().reminder;
    }
    return reminder.before.count === 0 ? 'ON_THE_DAY' : 'EARLIER';
  }

  private isCount(written: string, max: number): boolean {
    const count = Number(written);
    return Number.isInteger(count) && count >= 1 && count <= max;
  }

  private written<Unit extends SpanUnit>({ count, unit }: Span<Unit>): DraftInterval<Unit> {
    return { count: String(count), unit };
  }

  private intervalOf<Unit extends SpanUnit>({ count, unit }: DraftInterval<Unit>): Span<Unit> {
    return { count: Number(count), unit };
  }
}
