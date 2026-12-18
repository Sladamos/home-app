import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Task } from '../data/organizer-models';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { TaskSearchService } from '../shared/task-search.service';
import { CalendarMonthService } from './calendar-month.service';
import { DoneChip } from './done-chip';
import { DoneTask, ShownTaskService } from './shown-task.service';
import { TaskChip } from './task-chip';

@Component({
  selector: 'app-task-column',
  imports: [DoneChip, TaskChip, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (taskSearchService.searched(); as query) {
        <section class="task-column" data-testid="found">
          <h3>{{ t('organizer.calendar.found') }}</h3>
          @for (task of shownTaskService.tasks(); track task.id) {
            <app-task-chip
              [task]="task"
              [note]="task.due ? shortDay(task.due.date) : t('organizer.stat.undated')"
              (opened)="openTask(task)"
            />
          }
          @for (done of shownTaskService.done(); track done.id) {
            <app-done-chip [done]="done" [note]="shortDay(done.day)" (opened)="openDone(done)" />
          }
          @if (!shownTaskService.tasks().length && !shownTaskService.done().length) {
            <p class="count">{{ t('organizer.calendar.nothingFound', { query }) }}</p>
          }
        </section>
      } @else {
        <section class="task-column" data-testid="undated">
          <h3>{{ t('organizer.undated') }}</h3>
          @for (task of shownTaskService.undated(); track task.id) {
            <app-task-chip [task]="task" (opened)="organizerDialogService.openTask(task.id)" />
          } @empty {
            <p class="count">{{ t('organizer.calendar.none') }}</p>
          }
        </section>
      }
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TaskColumn {
  protected readonly taskSearchService = inject(TaskSearchService);
  protected readonly shownTaskService = inject(ShownTaskService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly calendarMonthService = inject(CalendarMonthService);
  private readonly localFormatService = inject(LocalFormatService);

  protected shortDay(day: string): string {
    return this.localFormatService.dayAndMonth(day);
  }

  protected openTask({ id, due }: Task): void {
    if (due) {
      this.calendarMonthService.showDay(due.date);
    }
    this.organizerDialogService.openTask(id);
  }

  protected openDone({ id, day }: DoneTask): void {
    this.calendarMonthService.showDay(day);
    this.organizerDialogService.openCompletion(id);
  }
}
