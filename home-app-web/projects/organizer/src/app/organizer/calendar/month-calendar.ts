import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerService } from '../data/organizer.service';
import { TodayService } from '../dates/today.service';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { TaskActionService } from '../dialog/task-action.service';
import { ShownWarrantyService } from '../warranty/shown-warranty.service';
import { WarrantyChip } from '../warranty/warranty-chip';
import { CalendarMonthService } from './calendar-month.service';
import { DoneChip } from './done-chip';
import { ShownTaskService } from './shown-task.service';
import { TaskChip } from './task-chip';

@Component({
  selector: 'app-month-calendar',
  imports: [AppIcon, DoneChip, TaskChip, TranslocoDirective, WarrantyChip],
  templateUrl: './month-calendar.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class MonthCalendar {
  private readonly organizerService = inject(OrganizerService);
  private readonly shownTaskService = inject(ShownTaskService);
  private readonly shownWarrantyService = inject(ShownWarrantyService);
  private readonly taskActionService = inject(TaskActionService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly calendarMonthService = inject(CalendarMonthService);
  protected readonly todayService = inject(TodayService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly days = computed(() =>
    this.shownTaskService.daysOf(this.calendarMonthService.month()).map((day) => ({
      ...day,
      warranties: this.shownWarrantyService.remindedOn(day.date),
      number: Number(day.date.slice(-2)),
      other: !day.date.startsWith(this.calendarMonthService.month()),
    })),
  );
  protected readonly dropDay = signal('');

  protected hover(event: DragEvent, day: string): void {
    event.preventDefault();
    this.dropDay.set(day);
  }

  protected drop(event: DragEvent, day: string): void {
    event.preventDefault();
    this.dropDay.set('');
    const taskId = event.dataTransfer?.getData('text/plain') ?? '';
    const task = this.organizerService.taskOf(taskId);
    if (task) {
      this.taskActionService.dropOn(task, day);
    }
  }

  protected addOn(event: MouseEvent, date: string): void {
    if ((event.target as HTMLElement).closest('.task-chip')) {
      return;
    }
    this.organizerDialogService.addTask({
      title: '',
      description: '',
      due: { date, time: '' },
      recurrence: null,
      reminder: { before: { count: 0, unit: 'DAY' }, repeatEveryDays: null },
    });
  }
}
