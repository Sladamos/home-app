import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AppIcon, ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { TrashedTask } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { CalendarDayService } from '../dates/calendar-day.service';
import { TodayService } from '../dates/today.service';
import { TaskActionService } from '../dialog/task-action.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';

@Component({
  selector: 'app-trash-page',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('organizer.side.trash') }}</h2>
        @if (organizerService.trash().length) {
          <button
            type="button"
            class="btn danger"
            data-testid="empty-trash"
            [disabled]="organizerSavingService.saving()"
            (click)="askToEmpty()"
          >
            <app-icon name="trash" />{{ t('organizer.trash.emptyIt') }}
          </button>
        }
      </div>
      <div class="rows">
        @for (task of organizerService.trash(); track task.id) {
          <div class="row-card" data-testid="trashed-task">
            <span class="open">
              <b>{{ task.title }}</b>
              <span class="meta">{{ t(leftKey(task), { count: daysLeft(task) }) }}</span>
            </span>
            <span class="actions">
              <button
                type="button"
                class="btn small"
                data-testid="restore"
                [disabled]="organizerSavingService.saving()"
                (click)="taskActionService.restore(task.id, task.title)"
              >
                {{ t('organizer.trash.restore') }}
              </button>
            </span>
          </div>
        } @empty {
          <div class="empty" data-testid="trash-empty">{{ t('organizer.trash.empty') }}</div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TrashPage {
  protected readonly organizerService = inject(OrganizerService);
  protected readonly taskActionService = inject(TaskActionService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly todayService = inject(TodayService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);

  protected daysLeft({ purgedOn }: TrashedTask): number {
    const days = this.calendarDayService.daysBetween(this.todayService.today(), purgedOn);
    return Math.max(days, 0);
  }

  protected leftKey(task: TrashedTask): string {
    return this.localFormatService.pluralKey('organizer.trash.left', this.daysLeft(task));
  }

  protected askToEmpty(): void {
    this.confirmService.ask({
      titleKey: 'organizer.trash.confirm.title',
      textKey: 'organizer.trash.confirm.text',
      cancelKey: 'app.cancel',
      confirmKey: 'organizer.trash.confirm.ok',
      danger: true,
      onConfirm: () => this.empty(),
    });
  }

  private empty(): void {
    const emptying = this.organizerService.emptyTrash();
    this.organizerSavingService.save(emptying, () =>
      this.toastService.show({ messageKey: 'organizer.toast.trashEmptied' }),
    );
  }
}
