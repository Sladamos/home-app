import { Injectable, inject } from '@angular/core';
import {
  Interval,
  PeriodUnit,
  Recurrence,
  RecurrenceKind,
  Reminder,
  TaskDue,
} from '../data/organizer-models';
import { TodayService } from '../dates/today.service';
import { TaskStart } from './organizer-dialog.service';

export type DraftRecurrence = 'NONE' | RecurrenceKind;
export const DRAFT_REMINDERS = ['NONE', 'ON_THE_DAY', 'EARLIER'] as const;
export type DraftReminder = (typeof DRAFT_REMINDERS)[number];

export interface DraftInterval {
  readonly count: string;
  readonly unit: PeriodUnit;
}

export interface TaskDraft {
  readonly title: string;
  readonly description: string;
  readonly dated: boolean;
  readonly date: string;
  readonly time: string;
  readonly recurrence: DraftRecurrence;
  readonly fixedEvery: DraftInterval;
  readonly afterDoneEvery: DraftInterval;
  readonly reminder: DraftReminder;
  readonly before: DraftInterval;
  readonly repeated: boolean;
  readonly repeatDays: string;
}

export interface TaskDraftErrors {
  readonly title?: string;
  readonly due?: string;
  readonly recurrence?: string;
  readonly reminder?: string;
}

const MAX_COUNT = 999;
const MAX_REPEAT_DAYS = 365;

@Injectable({ providedIn: 'root' })
export class TaskDraftService {
  private readonly todayService = inject(TodayService);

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
      reminder: 'ON_THE_DAY',
      before: { count: '2', unit: 'DAY' },
      repeated: false,
      repeatDays: '1',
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
      reminder: this.reminderChoice(reminder, !!due || !!recurrence),
      ...(before && { before }),
      repeated: !!reminder?.repeatEveryDays,
      repeatDays: String(reminder?.repeatEveryDays ?? empty.repeatDays),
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

  errorsOf(draft: TaskDraft): TaskDraftErrors {
    const every = draft.recurrence === 'FIXED' ? draft.fixedEvery : draft.afterDoneEvery;
    const badInterval = draft.recurrence !== 'NONE' && !this.isInterval(every);
    const couldRemind = draft.dated || draft.recurrence !== 'NONE';
    const reminds = couldRemind && draft.reminder !== 'NONE';
    const badBefore = reminds && draft.reminder === 'EARLIER' && !this.isInterval(draft.before);
    const badRepeat = reminds && draft.repeated && !this.isCount(draft.repeatDays, MAX_REPEAT_DAYS);
    return {
      ...(!draft.title.trim() && { title: 'organizer.error.title' }),
      ...(draft.dated && !draft.date && { due: 'organizer.error.date' }),
      ...(badInterval && { recurrence: 'organizer.error.count' }),
      ...(badRepeat && { reminder: 'organizer.error.repeat' }),
      ...(badBefore && { reminder: 'organizer.error.count' }),
    };
  }

  isInterval({ count }: DraftInterval): boolean {
    return this.isCount(count, MAX_COUNT);
  }

  private dueOf({ dated, date, time }: TaskDraft): TaskDue | null {
    return dated && date ? { date, time } : null;
  }

  private recurrenceOf({ recurrence, fixedEvery, afterDoneEvery }: TaskDraft): Recurrence | null {
    switch (recurrence) {
      case 'NONE':
        return null;
      case 'FIXED':
        return { kind: 'FIXED', every: this.intervalOf(fixedEvery) };
      case 'AFTER_DONE':
        return { kind: 'AFTER_DONE', every: this.intervalOf(afterDoneEvery) };
    }
  }

  private reminderOf({ reminder, before, repeated, repeatDays }: TaskDraft): Reminder | null {
    if (reminder === 'NONE') {
      return null;
    }
    return {
      before: reminder === 'EARLIER' ? this.intervalOf(before) : { count: 0, unit: 'DAY' },
      repeatEveryDays: repeated ? Number(repeatDays) : null,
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

  private written({ count, unit }: Interval): DraftInterval {
    return { count: String(count), unit };
  }

  private intervalOf({ count, unit }: DraftInterval): Interval {
    return { count: Number(count), unit };
  }
}
