export const PERIOD_UNITS = ['DAY', 'WEEK', 'MONTH', 'YEAR'] as const;
export type PeriodUnit = (typeof PERIOD_UNITS)[number];

export const CLOCK_UNITS = ['MINUTE', 'HOUR'] as const;
export type ClockUnit = (typeof CLOCK_UNITS)[number];

export const SPAN_UNITS = [...CLOCK_UNITS, ...PERIOD_UNITS] as const;
export type SpanUnit = (typeof SPAN_UNITS)[number];

export const RECURRENCE_UNITS = ['HOUR', ...PERIOD_UNITS] as const;
export type RecurrenceUnit = (typeof RECURRENCE_UNITS)[number];

export const REPEAT_UNITS = [...CLOCK_UNITS, 'DAY'] as const;
export type RepeatUnit = (typeof REPEAT_UNITS)[number];

export type RecurrenceKind = 'FIXED' | 'AFTER_DONE';

export type MoveScope = 'ONCE' | 'SCHEDULE';

export interface Span<Unit extends SpanUnit = SpanUnit> {
  readonly count: number;
  readonly unit: Unit;
}

export type Interval = Span<PeriodUnit>;

export interface TaskDue {
  readonly date: string;
  readonly time: string;
}

export interface Recurrence {
  readonly kind: RecurrenceKind;
  readonly every: Span<RecurrenceUnit>;
  readonly quietAtNight?: boolean;
}

export interface Reminder {
  readonly before: Span;
  readonly every: Span<RepeatUnit> | null;
  /** Rings on the phone and again every few minutes until answered. */
  readonly important?: boolean;
}

export interface TaskTiming {
  readonly due: TaskDue | null;
  readonly recurrence: Recurrence | null;
  readonly reminder: Reminder | null;
}

export interface TaskPlan extends TaskTiming {
  readonly id: string;
  readonly title: string;
  readonly description: string;
}

export interface TaskSchedule {
  readonly date: string;
  readonly dayOfMonth: number;
}

export interface ScheduledTiming extends TaskTiming {
  readonly schedule: TaskSchedule | null;
}

export interface Task extends TaskPlan {
  readonly schedule: TaskSchedule | null;
  readonly nextDateIfDoneToday: string | null;
  readonly nextTimeIfDoneNow: string | null;
  readonly finished: boolean;
}

export type NextDue =
  | { readonly choice: 'SCHEDULE' }
  | { readonly choice: 'UNDATED' }
  | { readonly choice: 'CHOSEN'; readonly due: TaskDue };

export interface Completion {
  readonly id: string;
  readonly taskId: string;
  readonly doneOn: string;
  readonly due: TaskDue | null;
  readonly forgotten: boolean;
}

export interface TrashedTask {
  readonly id: string;
  readonly title: string;
  readonly trashedOn: string;
  readonly purgedOn: string;
}

export interface PhoneTask {
  readonly id: string;
  readonly text: string;
  readonly description: string;
  readonly writtenAt: string;
}

export interface ReminderSettings {
  readonly reminderHour: string;
  readonly desktopNotices: boolean;
  readonly quietHours: QuietHours;
}

export interface QuietHours {
  readonly on: boolean;
  readonly from: string;
  readonly to: string;
}

export interface BackupSummary {
  readonly createdAt: string;
  readonly tasks: number;
  readonly warranties: number;
  readonly equipment: number;
  readonly stickyNotes: number;
  readonly checklists: number;
  readonly notePages: number;
}
