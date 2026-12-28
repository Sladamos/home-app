import { A11yModule } from '@angular/cdk/a11y';
import { ChangeDetectionStrategy, Component, computed, inject, input, signal } from '@angular/core';
import { DateField } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Task } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskTextService } from '../shared/task-text.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { OrganizerDialogService } from './organizer-dialog.service';
import { TaskActionService } from './task-action.service';

@Component({
  selector: 'app-completion-form',
  imports: [A11yModule, DateField, OrganizerModal, TranslocoDirective],
  templateUrl: './completion-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CompletionForm {
  private readonly organizerService = inject(OrganizerService);
  private readonly organizerDialogService = inject(OrganizerDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  protected readonly taskActionService = inject(TaskActionService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly taskTextService = inject(TaskTextService);

  readonly taskId = input.required<string>();

  protected readonly task = computed(() => this.organizerService.taskOf(this.taskId()));
  protected readonly choosing = signal(false);
  protected readonly date = signal('');
  protected readonly submitted = signal(false);
  protected readonly changed = computed(() => this.choosing() && !!this.date());
  protected readonly proposed = computed(() => ({
    date: this.task()?.nextDateIfDoneToday ?? '',
    time: this.task()?.nextTimeIfDoneNow ?? this.task()?.due?.time ?? '',
  }));

  protected accept(task: Task): void {
    if (!this.choosing()) {
      this.taskActionService.complete(task, { choice: 'SCHEDULE' });
      return;
    }
    this.submitted.set(true);
    if (this.date()) {
      const due = { date: this.date(), time: task.due?.time ?? '' };
      this.taskActionService.complete(task, { choice: 'CHOSEN', due });
    }
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.organizerDialogService.close());
  }
}
