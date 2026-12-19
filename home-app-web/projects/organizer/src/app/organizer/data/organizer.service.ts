import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, defer, filter, forkJoin, map, switchMap, tap } from 'rxjs';
import { OrganizerApiService } from './organizer-api.service';
import {
  Completion,
  MoveScope,
  NextDue,
  ReminderSettings,
  Task,
  TaskDue,
  TaskPlan,
  TrashedTask,
} from './organizer-models';

export type OrganizerLoading = 'LOADING' | 'READY' | 'FAILED';

interface OrganizerContents {
  readonly tasks: readonly Task[];
  readonly completions: readonly Completion[];
  readonly trash: readonly TrashedTask[];
}

@Injectable({ providedIn: 'root' })
export class OrganizerService {
  private readonly organizerApiService = inject(OrganizerApiService);

  private readonly currentLoading = signal<OrganizerLoading>('LOADING');
  private readonly contents = signal<OrganizerContents>({ tasks: [], completions: [], trash: [] });
  private readonly currentSettings = signal<ReminderSettings>({
    reminderHour: '08:00',
    desktopNotices: true,
    quietHours: { on: true, from: '22:00', to: '08:00' },
  });
  private newestRead = 0;

  readonly loading = this.currentLoading.asReadonly();
  readonly settings = this.currentSettings.asReadonly();
  readonly trash = computed(() => this.contents().trash);
  readonly completions = computed(() => this.contents().completions);
  readonly history = computed(() => this.completions().filter(({ forgotten }) => !forgotten));
  readonly waitingTasks = computed(() => this.contents().tasks.filter((task) => !task.finished));

  load(): void {
    this.currentLoading.set('LOADING');
    this.reload();
  }

  reload(): void {
    forkJoin({
      settings: this.organizerApiService.settings(),
      contents: this.readContents(),
    }).subscribe({
      next: ({ settings, contents }) => {
        this.currentSettings.set(settings);
        this.contents.set(contents);
        this.currentLoading.set('READY');
      },
      error: () =>
        this.currentLoading.update((loading) => (loading === 'READY' ? 'READY' : 'FAILED')),
    });
  }

  taskOf(id: string | null): Task | undefined {
    return this.contents().tasks.find((task) => task.id === id);
  }

  completionOf(id: string): Completion | undefined {
    return this.completions().find((completion) => completion.id === id);
  }

  newestCompletionOf(taskId: string): Completion | undefined {
    return this.completions().find((completion) => completion.taskId === taskId);
  }

  saveTask(plan: TaskPlan): Observable<void> {
    return this.changing(this.organizerApiService.saveTask(plan));
  }

  moveTask(id: string, due: TaskDue, scope: MoveScope): Observable<void> {
    return this.changing(this.organizerApiService.moveTask(id, due, scope));
  }

  complete(completion: Completion, next: NextDue): Observable<void> {
    return this.changing(this.organizerApiService.complete(completion, next));
  }

  undoCompletion(completion: Completion): Observable<void> {
    return this.changing(this.organizerApiService.undoCompletion(completion));
  }

  forgetCompletion(completion: Completion): Observable<void> {
    return this.changing(this.organizerApiService.changeForgotten(completion, true));
  }

  recallCompletion(completion: Completion): Observable<void> {
    return this.changing(this.organizerApiService.changeForgotten(completion, false));
  }

  clearHistory(doneBefore: string): Observable<void> {
    return this.changing(this.organizerApiService.clearHistory(doneBefore));
  }

  moveToTrash(id: string): Observable<void> {
    return this.changing(this.organizerApiService.moveToTrash(id));
  }

  restoreFromTrash(id: string): Observable<void> {
    return this.changing(this.organizerApiService.restoreFromTrash(id));
  }

  emptyTrash(): Observable<void> {
    return this.changing(this.organizerApiService.emptyTrash());
  }

  saveSettings(settings: ReminderSettings): Observable<void> {
    return this.organizerApiService.saveSettings(settings).pipe(
      tap((saved) => this.currentSettings.set(saved)),
      map(() => undefined),
    );
  }

  private changing(change: Observable<unknown>): Observable<void> {
    return change.pipe(
      switchMap(() => this.readContents()),
      tap((contents) => this.contents.set(contents)),
      map(() => undefined),
    );
  }

  private readContents(): Observable<OrganizerContents> {
    return defer(() => {
      this.newestRead += 1;
      const read = this.newestRead;
      return forkJoin({
        tasks: this.organizerApiService.tasks(),
        completions: this.organizerApiService.completions(),
        trash: this.organizerApiService.trash(),
      }).pipe(filter(() => read === this.newestRead));
    });
  }
}
