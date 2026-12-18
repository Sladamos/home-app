import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { TaskActionService } from '../dialog/task-action.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskTextService } from '../shared/task-text.service';
import { ShownTaskService } from './shown-task.service';

@Component({
  selector: 'app-late-tasks',
  imports: [AppIcon, TranslocoDirective],
  template: `
    @let late = shownTaskService.late();
    @if (late.length) {
      <section data-testid="late-tasks" *transloco="let t">
        <h3 class="day late">
          {{ t('organizer.calendar.late') }} <b>{{ late.length }}</b>
        </h3>
        <div class="rows">
          @for (task of late; track task.id) {
            <div class="row-card late" data-testid="late-task">
              <button type="button" class="open" (click)="organizerDialogService.openTask(task.id)">
                <b>{{ task.title }}</b>
                <span class="meta">
                  <span>{{
                    t('organizer.history.due', { when: taskTextService.due(task.due) })
                  }}</span>
                  @if (task.recurrence) {
                    <span><app-icon name="repeat" />{{ taskTextService.recurrence(task) }}</span>
                  }
                </span>
              </button>
              <span class="ago">{{ taskTextService.daysAgo(task.due?.date ?? '') }}</span>
              <span class="actions">
                <button
                  type="button"
                  class="btn small"
                  data-testid="late-move"
                  (click)="organizerDialogService.moveTask(task.id, '')"
                >
                  {{ t('organizer.task.move') }}
                </button>
                <button
                  type="button"
                  class="btn small"
                  data-testid="late-done"
                  [disabled]="organizerSavingService.saving()"
                  (click)="taskActionService.finish(task)"
                >
                  <app-icon name="check" />{{ t('organizer.task.done') }}
                </button>
              </span>
            </div>
          }
        </div>
      </section>
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LateTasks {
  protected readonly shownTaskService = inject(ShownTaskService);
  protected readonly taskTextService = inject(TaskTextService);
  protected readonly taskActionService = inject(TaskActionService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
}
