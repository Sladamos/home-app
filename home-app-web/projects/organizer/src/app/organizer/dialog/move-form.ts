import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Interval, MoveScope, PERIOD_UNITS } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { CalendarDayService } from '../dates/calendar-day.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskTextService } from '../shared/task-text.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { IntervalField } from './interval-field';
import { OrganizerDialogService } from './organizer-dialog.service';
import { DraftInterval, TaskDraftService } from './task-draft.service';

interface QuickShift {
  readonly name: string;
  readonly interval: Interval;
}

export const QUICK_SHIFTS: readonly QuickShift[] = [
  { name: 'dayBack', interval: { count: -1, unit: 'DAY' } },
  { name: 'day', interval: { count: 1, unit: 'DAY' } },
  { name: 'week', interval: { count: 1, unit: 'WEEK' } },
  { name: 'month', interval: { count: 1, unit: 'MONTH' } },
];
export const MOVE_SCOPES: readonly MoveScope[] = ['ONCE', 'SCHEDULE'];

@Component({
  selector: 'app-move-form',
  imports: [DateField, IntervalField, OrganizerModal, TranslocoDirective],
  templateUrl: './move-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MoveForm implements OnInit {
  private readonly organizerService = inject(OrganizerService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly taskDraftService = inject(TaskDraftService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly taskTextService = inject(TaskTextService);

  readonly taskId = input.required<string>();
  readonly startDate = input('');

  protected readonly quickShifts = QUICK_SHIFTS;
  protected readonly periodUnits = PERIOD_UNITS;
  protected readonly scopes = MOVE_SCOPES;
  protected readonly task = computed(() => this.organizerService.taskOf(this.taskId()));
  protected readonly date = signal('');
  protected readonly scope = signal<MoveScope>('ONCE');
  protected readonly back = signal(false);
  protected readonly by = signal<DraftInterval>({ count: '3', unit: 'DAY' });
  protected readonly submitted = signal(false);
  protected readonly badCount = signal(false);
  protected readonly scheduled = computed(
    () => this.task()?.recurrence?.kind === 'FIXED' && !!this.task()?.due,
  );
  protected readonly newDue = computed(() => ({
    date: this.date(),
    time: this.task()?.due?.time ?? '',
  }));
  protected readonly changed = computed(
    () => this.date() !== this.startDate() || this.scope() !== 'ONCE',
  );

  ngOnInit(): void {
    this.date.set(this.startDate());
  }

  protected shiftBy(interval: Interval): void {
    const due = this.task()?.due;
    if (due) {
      this.badCount.set(false);
      this.date.set(this.calendarDayService.plus(due.date, interval));
    }
  }

  protected shiftByWritten(): void {
    const by = this.by();
    if (!this.taskDraftService.isInterval(by)) {
      this.badCount.set(true);
      return;
    }
    const count = Number(by.count);
    this.shiftBy({ count: this.back() ? -count : count, unit: by.unit });
  }

  protected changeDirection(event: Event): void {
    this.back.set((event.target as HTMLSelectElement).value === 'back');
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const task = this.task();
    if (!task || !this.date()) {
      return;
    }
    const due = this.newDue();
    const moving = this.organizerService.moveTask(task.id, due, this.scope());
    this.organizerSavingService.save(moving, () => {
      this.organizerDialogService.close();
      const params = { title: task.title, when: this.taskTextService.due(due) };
      this.toastService.show({ messageKey: 'organizer.toast.moved', params });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.organizerDialogService.close());
  }
}
