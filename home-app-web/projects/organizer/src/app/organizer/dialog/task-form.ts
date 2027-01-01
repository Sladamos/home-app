import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { AppIcon, DateField, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { RECURRENCE_UNITS, REPEAT_UNITS, RepeatUnit, SPAN_UNITS } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { TodayService } from '../dates/today.service';
import { PhoneTaskService } from '../phone/phone-task.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskTextService } from '../shared/task-text.service';
import { TimeField } from '../shared/time-field';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { IntervalField } from './interval-field';
import { OrganizerDialogService, TaskStart } from './organizer-dialog.service';
import {
  DRAFT_REMINDERS,
  DraftInterval,
  DraftRecurrence,
  TaskDraft,
  TaskDraftErrors,
  TaskDraftService,
} from './task-draft.service';

@Component({
  selector: 'app-task-form',
  imports: [
    A11yModule,
    AppIcon,
    DateField,
    IntervalField,
    OrganizerModal,
    TimeField,
    TranslocoDirective,
  ],
  templateUrl: './task-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TaskForm implements OnInit {
  protected readonly organizerService = inject(OrganizerService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly taskDraftService = inject(TaskDraftService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly todayService = inject(TodayService);
  private readonly toastService = inject(ToastService);
  private readonly phoneTaskService = inject(PhoneTaskService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly taskTextService = inject(TaskTextService);

  readonly taskId = input<string | null>(null);
  readonly start = input<TaskStart | null>(null);
  readonly phoneTaskId = input<string | null>(null);
  private readonly newTaskId = crypto.randomUUID();

  protected readonly reminders = DRAFT_REMINDERS;
  protected readonly recurrenceUnits = RECURRENCE_UNITS;
  protected readonly spanUnits = SPAN_UNITS;
  protected readonly repeatUnits = REPEAT_UNITS;
  protected readonly draft = signal<TaskDraft>(this.taskDraftService.empty());
  private readonly saved = signal<TaskDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<TaskDraftErrors>(() =>
    this.submitted() ? this.taskDraftService.errorsOf(this.draft()) : {},
  );
  protected readonly hourly = computed(() => {
    const draft = this.draft();
    return draft.recurrence !== 'NONE' && this.taskDraftService.chosenEvery(draft).unit === 'HOUR';
  });
  protected readonly recurrences = computed<readonly { kind: DraftRecurrence; allowed: boolean }[]>(
    () => [
      { kind: 'NONE', allowed: true },
      { kind: 'FIXED', allowed: this.draft().dated || this.saved().recurrence === 'FIXED' },
      { kind: 'AFTER_DONE', allowed: true },
    ],
  );
  protected readonly timing = computed(() => {
    const planned = this.taskDraftService.startOf(this.draft());
    const task = this.organizerService.taskOf(this.taskId());
    const keepsSchedule =
      task?.due?.date === planned.due?.date &&
      JSON.stringify(task?.recurrence) === JSON.stringify(planned.recurrence);
    return { ...planned, schedule: (keepsSchedule && task?.schedule) || null };
  });
  protected readonly understandable = computed(() => {
    const titled = { ...this.draft(), title: '-' };
    return !Object.keys(this.taskDraftService.errorsOf(titled)).length;
  });
  protected readonly fixedDay = computed(() => {
    const { date, fixedEvery } = this.draft();
    const day = this.timing().schedule?.date ?? date;
    return {
      unit: date ? fixedEvery.unit : null,
      weekday: date ? this.localFormatService.weekday(day) : '',
      dayOfMonth: this.timing().schedule?.dayOfMonth ?? Number(date.slice(-2)),
      dayOfYear: date ? this.localFormatService.dayAndLongMonth(day) : '',
    };
  });

  ngOnInit(): void {
    const start = this.organizerService.taskOf(this.taskId()) ?? this.start();
    if (!start) {
      return;
    }
    const draft = this.taskDraftService.draftOf(start);
    const alreadyWritten = !this.taskId() && !this.phoneTaskId() && !!start.title;
    this.draft.set(draft);
    this.saved.set(alreadyWritten ? this.taskDraftService.empty() : draft);
    this.submitted.set(alreadyWritten && !!this.taskDraftService.errorsOf(draft).reminder);
  }

  protected change(change: Partial<TaskDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeText(field: 'title' | 'description', event: Event): void {
    const { value } = event.target as HTMLInputElement | HTMLTextAreaElement;
    this.change({ [field]: value });
  }

  protected changeQuietAtNight(event: Event): void {
    this.change({ quietAtNight: (event.target as HTMLInputElement).checked });
  }

  protected changeImportant(event: Event): void {
    this.change({ important: (event.target as HTMLInputElement).checked });
  }

  protected changeRepeated(event: Event): void {
    this.change({ repeated: (event.target as HTMLInputElement).checked });
  }

  protected changeRepeat(repeat: DraftInterval<RepeatUnit>): void {
    this.draft.update((draft) => this.taskDraftService.withRepeat(draft, repeat));
  }

  protected giveDate(): void {
    this.change({ dated: true, date: this.draft().date || this.todayService.today() });
  }

  protected takeDate(): void {
    const { recurrence } = this.draft();
    const becomesFixed = recurrence === 'FIXED' && this.saved().recurrence !== 'FIXED';
    this.change({ dated: false, recurrence: becomesFixed ? 'AFTER_DONE' : recurrence });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const start = this.taskDraftService.startOf(this.draft());
    const taskId = this.taskId();
    const id = taskId ?? this.phoneTaskId() ?? this.newTaskId;
    const saving = this.organizerService.saveTask({ ...start, id });
    this.organizerSavingService.save(saving, () => {
      this.phoneTaskService.forget(id);
      this.close();
      const params = { title: start.title, when: this.taskTextService.due(start.due) };
      const messageKey = taskId ? 'organizer.toast.saved' : 'organizer.toast.added';
      this.toastService.show({ messageKey, params });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.close());
  }

  private close(): void {
    const taskId = this.taskId();
    if (taskId) {
      this.organizerDialogService.openTask(taskId);
      return;
    }
    this.organizerDialogService.close();
  }
}
