import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { ShownTaskService } from '../calendar/shown-task.service';
import { OrganizerService } from '../data/organizer.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskTextService } from '../shared/task-text.service';
import { OrganizerDialogService } from './organizer-dialog.service';
import { TaskActionService } from './task-action.service';

@Component({
  selector: 'app-task-details',
  imports: [AppIcon, OrganizerModal, TranslocoDirective],
  templateUrl: './task-details.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TaskDetails {
  private readonly organizerService = inject(OrganizerService);
  protected readonly shownTaskService = inject(ShownTaskService);
  protected readonly taskTextService = inject(TaskTextService);
  protected readonly taskActionService = inject(TaskActionService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);

  readonly taskId = input.required<string>();
  protected readonly task = computed(() => this.organizerService.taskOf(this.taskId()));
  protected readonly lastDone = computed(
    () => this.organizerService.newestCompletionOf(this.taskId())?.doneOn,
  );
}
