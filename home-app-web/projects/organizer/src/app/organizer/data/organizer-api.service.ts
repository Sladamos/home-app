import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import {
  OrganizerBackupSummaryView,
  OrganizerCompletionView,
  OrganizerDueView,
  OrganizerPhoneTaskView,
  OrganizerReminderSettingsView,
  OrganizerTaskView,
  OrganizerTrashedTaskView,
  PutOrganizerCompletionRequest,
  PutOrganizerTaskDueRequest,
  PutOrganizerTaskRequest,
} from '../../api/organizer';
import {
  BackupSummary,
  Completion,
  MoveScope,
  NextDue,
  PhoneTask,
  Recurrence,
  Reminder,
  ReminderSettings,
  Task,
  TaskDue,
  TaskPlan,
  TaskSchedule,
  TrashedTask,
} from './organizer-models';

const API = '/api/organizer';
const BINARY = { 'Content-Type': 'application/octet-stream' };
const HOUR_AND_MINUTE_LENGTH = 5;

export interface OrganizerBackupFile {
  readonly name: string;
  readonly content: Blob;
}

@Injectable({ providedIn: 'root' })
export class OrganizerApiService {
  private readonly httpClient = inject(HttpClient);

  tasks(): Observable<readonly Task[]> {
    return this.httpClient
      .get<OrganizerTaskView[]>(`${API}/tasks`)
      .pipe(map((views) => views.map((view) => this.taskOf(view))));
  }

  completions(): Observable<readonly Completion[]> {
    return this.httpClient
      .get<OrganizerCompletionView[]>(`${API}/completions`)
      .pipe(map((views) => views.map((view) => ({ ...view, due: this.dueOf(view) }))));
  }

  trash(): Observable<readonly TrashedTask[]> {
    return this.httpClient.get<OrganizerTrashedTaskView[]>(`${API}/trash`);
  }

  phoneTasks(): Observable<readonly PhoneTask[]> {
    return this.httpClient.get<OrganizerPhoneTaskView[]>(`${API}/phone-tasks`);
  }

  removePhoneTask(id: string): Observable<void> {
    return this.httpClient.delete<void>(`${API}/phone-tasks/${id}`);
  }

  settings(): Observable<ReminderSettings> {
    return this.httpClient
      .get<OrganizerReminderSettingsView>(`${API}/settings`)
      .pipe(map((view) => this.settingsOf(view)));
  }

  saveTask(plan: TaskPlan): Observable<unknown> {
    const { id, title, description, due, recurrence, reminder } = plan;
    const request: PutOrganizerTaskRequest = {
      title,
      description,
      ...(due && { due: this.dueRequest(due) }),
      recurrence: this.recurrenceRequest(recurrence),
      ...(reminder && { reminder: this.reminderRequest(reminder) }),
    };
    return this.httpClient.put(`${API}/tasks/${id}`, request);
  }

  moveTask(id: string, due: TaskDue, scope: MoveScope): Observable<unknown> {
    const request: PutOrganizerTaskDueRequest = { ...this.dueRequest(due), scope };
    return this.httpClient.put(`${API}/tasks/${id}/due`, request);
  }

  complete({ id, taskId, doneOn }: Completion, next: NextDue): Observable<unknown> {
    const request: PutOrganizerCompletionRequest = {
      doneOn,
      next: next.choice,
      ...(next.choice === 'CHOSEN' && { nextDue: this.dueRequest(next.due) }),
    };
    return this.httpClient.put(`${API}/tasks/${taskId}/completions/${id}`, request);
  }

  undoCompletion({ id, taskId }: Completion): Observable<unknown> {
    return this.httpClient.delete(`${API}/tasks/${taskId}/completions/${id}`);
  }

  moveToTrash(id: string): Observable<unknown> {
    return this.httpClient.put(`${API}/trash/${id}`, null);
  }

  restoreFromTrash(id: string): Observable<unknown> {
    return this.httpClient.delete(`${API}/trash/${id}`);
  }

  emptyTrash(): Observable<unknown> {
    return this.httpClient.delete(`${API}/trash`);
  }

  saveSettings(settings: ReminderSettings): Observable<ReminderSettings> {
    return this.httpClient
      .put<OrganizerReminderSettingsView>(`${API}/settings`, settings)
      .pipe(map((view) => this.settingsOf(view)));
  }

  downloadBackup(): Observable<OrganizerBackupFile> {
    return this.httpClient.get(`${API}/backup`, { observe: 'response', responseType: 'blob' }).pipe(
      map((response) => {
        const disposition = response.headers.get('Content-Disposition') ?? '';
        const name = /filename="([^"]+)"/.exec(disposition)?.[1] ?? 'organizer-backup.json';
        return { name, content: response.body ?? new Blob() };
      }),
    );
  }

  backupSummary(file: Blob): Observable<BackupSummary> {
    return this.httpClient.post<OrganizerBackupSummaryView>(`${API}/backup/summary`, file, {
      headers: BINARY,
    });
  }

  restoreBackup(file: Blob): Observable<unknown> {
    return this.httpClient.put(`${API}/backup`, file, { headers: BINARY });
  }

  private taskOf(view: OrganizerTaskView): Task {
    const { id, title, description, finished } = view;
    return {
      id,
      title,
      description,
      due: this.dueOf(view),
      recurrence: this.recurrenceOf(view),
      reminder: this.reminderOf(view),
      schedule: this.scheduleOf(view),
      nextDateIfDoneToday: view.nextDateIfDoneToday ?? null,
      finished,
    };
  }

  private recurrenceOf({ recurrence }: OrganizerTaskView): Recurrence | null {
    const { kind, everyCount, everyUnit } = recurrence;
    return kind !== 'NONE' && everyCount && everyUnit
      ? { kind, every: { count: everyCount, unit: everyUnit } }
      : null;
  }

  private reminderOf({ reminder }: OrganizerTaskView): Reminder | null {
    return reminder
      ? {
          before: { count: reminder.beforeCount, unit: reminder.beforeUnit },
          repeatEveryDays: reminder.repeatEveryDays ?? null,
        }
      : null;
  }

  private scheduleOf({ scheduledOn, scheduledDayOfMonth }: OrganizerTaskView): TaskSchedule | null {
    return scheduledOn && scheduledDayOfMonth
      ? { date: scheduledOn, dayOfMonth: scheduledDayOfMonth }
      : null;
  }

  private dueOf({ due }: { readonly due?: OrganizerDueView }): TaskDue | null {
    return due ? { date: due.date, time: this.hourAndMinute(due.time ?? '') } : null;
  }

  private settingsOf(view: OrganizerReminderSettingsView): ReminderSettings {
    return { ...view, reminderHour: this.hourAndMinute(view.reminderHour) };
  }

  private hourAndMinute(time: string): string {
    return time.slice(0, HOUR_AND_MINUTE_LENGTH);
  }

  private dueRequest({ date, time }: TaskDue): { date: string; time?: string } {
    return time ? { date, time } : { date };
  }

  private recurrenceRequest(
    recurrence: Recurrence | null,
  ): NonNullable<PutOrganizerTaskRequest['recurrence']> {
    if (!recurrence) {
      return { kind: 'NONE' };
    }
    const { count, unit } = recurrence.every;
    return { kind: recurrence.kind, everyCount: count, everyUnit: unit };
  }

  private reminderRequest({
    before,
    repeatEveryDays,
  }: Reminder): NonNullable<PutOrganizerTaskRequest['reminder']> {
    return {
      beforeCount: before.count,
      beforeUnit: before.unit,
      ...(repeatEveryDays && { repeatEveryDays }),
    };
  }
}
