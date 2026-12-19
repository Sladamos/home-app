import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { EMPTY, Observable, catchError, concat, tap } from 'rxjs';
import { OrganizerApiService } from '../data/organizer-api.service';
import { PhoneTask, ScheduledTiming, TaskPlan } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { TaskSentenceService } from '../quick/task-sentence.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';

const LONGEST_TITLE = 200;
const DAY_LENGTH = 10;
const MINUTES_END = 16;

export interface ReadPhoneTask extends PhoneTask {
  readonly plan: TaskPlan;
  readonly timing: ScheduledTiming;
}

@Injectable({ providedIn: 'root' })
export class PhoneTaskService {
  private readonly organizerApiService = inject(OrganizerApiService);
  private readonly organizerService = inject(OrganizerService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly taskSentenceService = inject(TaskSentenceService);
  private readonly toastService = inject(ToastService);

  private readonly stored = signal<readonly PhoneTask[]>([]);
  private readonly skipped = signal<ReadonlySet<string>>(new Set());

  readonly waiting = computed<readonly ReadPhoneTask[]>(() =>
    this.stored()
      .filter(({ id }) => !this.skipped().has(id))
      .map((phoneTask) => this.read(phoneTask)),
  );
  readonly ready = computed(() => this.waiting().filter(({ plan }) => !!plan.title));

  check(): void {
    this.organizerApiService
      .phoneTasks()
      .pipe(catchError(() => EMPTY))
      .subscribe((phoneTasks) => {
        const unsaved = phoneTasks.filter(({ id }) => !this.organizerService.taskOf(id));
        this.stored.set(unsaved);
      });
  }

  approve(phoneTasks: readonly ReadPhoneTask[]): void {
    const saving = phoneTasks.map(({ plan }) => this.saving(plan));
    this.organizerSavingService.save(concat(...saving), () =>
      this.toastService.show({ messageKey: 'organizer.phone.approved' }),
    );
  }

  forget(id: string): void {
    this.stored.update((phoneTasks) => phoneTasks.filter((waiting) => waiting.id !== id));
  }

  skip(id: string): void {
    this.skipped.update((skipped) => new Set(skipped).add(id));
    this.toastService.show({
      messageKey: 'organizer.phone.skipped',
      undo: () => this.bringBack(id),
      gone: () => this.remove(id),
    });
  }

  private saving(plan: TaskPlan): Observable<unknown> {
    return this.organizerService.saveTask(plan).pipe(tap(() => this.forget(plan.id)));
  }

  private remove(id: string): void {
    this.organizerApiService.removePhoneTask(id).subscribe({
      next: () => {
        this.forget(id);
        this.bringBack(id);
      },
      error: () => this.bringBack(id),
    });
  }

  private bringBack(id: string): void {
    this.skipped.update((skipped) => new Set([...skipped].filter((other) => other !== id)));
  }

  private read(phoneTask: PhoneTask): ReadPhoneTask {
    const { id, text, writtenAt } = phoneTask;
    const day = writtenAt.slice(0, DAY_LENGTH);
    const time = writtenAt.slice(DAY_LENGTH + 1, MINUTES_END);
    const sentence = this.taskSentenceService.read(text, { day, time });
    const sentenceKept = text.length > LONGEST_TITLE ? [text] : [];
    const description = [...sentenceKept, phoneTask.description].join('\n\n').trim();
    const plan = { ...sentence, id, description };
    return { ...phoneTask, plan, timing: { ...plan, schedule: null } };
  }
}
