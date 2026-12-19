export const PERIOD_UNITS = ['DAY', 'WEEK', 'MONTH', 'YEAR'] as const;
export type PeriodUnit = (typeof PERIOD_UNITS)[number];

export type RecurrenceKind = 'FIXED' | 'AFTER_DONE';

export type MoveScope = 'ONCE' | 'SCHEDULE';

export interface Interval {
  readonly count: number;
  readonly unit: PeriodUnit;
}

export interface TaskDue {
  readonly date: string;
  readonly time: string;
}

export interface Recurrence {
  readonly kind: RecurrenceKind;
  readonly every: Interval;
}

export interface Reminder {
  readonly before: Interval;
  readonly repeatEveryDays: number | null;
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
}

export interface BackupSummary {
  readonly createdAt: string;
  readonly tasks: number;
  readonly warranties: number;
  readonly equipment: number;
  readonly stickyNotes: number;
  readonly notePages: number;
}
