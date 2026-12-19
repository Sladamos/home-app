import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerService } from '../data/organizer.service';
import { HistoryActionService } from '../history/history-action.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskTextService } from '../shared/task-text.service';
import { OrganizerDialogService } from './organizer-dialog.service';
import { TaskActionService } from './task-action.service';

@Component({
  selector: 'app-completion-details',
  imports: [OrganizerModal, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <app-organizer-modal
        testId="completion-details"
        [heading]="task()?.title ?? t('organizer.task.notFound')"
        [struck]="!!task()"
        (closed)="organizerDialogService.close()"
      >
        @if (completion(); as completion) {
          <dl class="facts">
            <dt>{{ t('organizer.completion.doneOn') }}</dt>
            <dd>{{ taskTextService.fullDay(completion.doneOn) }}</dd>
            <dt>{{ t('organizer.completion.dueWas') }}</dt>
            <dd>
              {{
                completion.due ? taskTextService.fullDue(completion.due) : t('organizer.undated')
              }}
            </dd>
          </dl>
          <div class="d-footer">
            @if (newest()) {
              <button
                type="button"
                class="btn left"
                data-testid="undo-completion"
                [disabled]="organizerSavingService.saving()"
                (click)="taskActionService.undo(completion)"
              >
                {{ t('organizer.completion.undo') }}
              </button>
            }
            <button
              type="button"
              class="btn danger"
              data-testid="forget-completion"
              [disabled]="organizerSavingService.saving()"
              (click)="historyActionService.forget(completion)"
            >
              {{ t('organizer.history.forget') }}
            </button>
            <button
              type="button"
              class="btn primary"
              data-testid="close"
              (click)="organizerDialogService.close()"
            >
              {{ t('organizer.completion.ok') }}
            </button>
          </div>
        }
      </app-organizer-modal>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CompletionDetails {
  private readonly organizerService = inject(OrganizerService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly historyActionService = inject(HistoryActionService);
  protected readonly taskActionService = inject(TaskActionService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly taskTextService = inject(TaskTextService);

  readonly completionId = input.required<string>();
  protected readonly completion = computed(() =>
    this.organizerService.completionOf(this.completionId()),
  );
  protected readonly task = computed(() =>
    this.organizerService.taskOf(this.completion()?.taskId ?? null),
  );
  protected readonly newest = computed(() => {
    const taskId = this.completion()?.taskId ?? '';
    return this.organizerService.newestCompletionOf(taskId)?.id === this.completionId();
  });
}
