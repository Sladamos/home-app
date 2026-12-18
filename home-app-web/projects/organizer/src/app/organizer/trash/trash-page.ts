import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon, ConfirmService, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { concat } from 'rxjs';
import { TrashedTask } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { CalendarDayService } from '../dates/calendar-day.service';
import { TodayService } from '../dates/today.service';
import { TaskActionService } from '../dialog/task-action.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { WarrantyActionService } from '../warranty/warranty-action.service';
import { WarrantyService } from '../warranty/warranty.service';

interface TrashedThing extends TrashedTask {
  readonly warranty: boolean;
  readonly testId: string;
}

@Component({
  selector: 'app-trash-page',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('organizer.side.trash') }}</h2>
        @if (trashed().length) {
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
        @for (thing of trashed(); track thing.id) {
          <div class="row-card" [attr.data-testid]="thing.testId">
            <span class="open">
              <b>{{
                thing.warranty ? t('organizer.warranty.named', { name: thing.title }) : thing.title
              }}</b>
              <span class="meta">{{ t(leftKey(thing), { count: daysLeft(thing) }) }}</span>
            </span>
            <span class="actions">
              <button
                type="button"
                class="btn small"
                data-testid="restore"
                [disabled]="organizerSavingService.saving()"
                (click)="restore(thing)"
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
  private readonly organizerService = inject(OrganizerService);
  private readonly warrantyService = inject(WarrantyService);
  private readonly warrantyActionService = inject(WarrantyActionService);
  private readonly taskActionService = inject(TaskActionService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly todayService = inject(TodayService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);

  protected readonly trashed = computed<readonly TrashedThing[]>(() => {
    const tasks = this.organizerService
      .trash()
      .map((task) => ({ ...task, warranty: false, testId: 'trashed-task' }));
    const warranties = this.warrantyService.trash().map(({ name, ...warranty }) => ({
      ...warranty,
      title: name,
      warranty: true,
      testId: 'trashed-warranty',
    }));
    return [...tasks, ...warranties].sort((first, second) =>
      second.trashedOn.localeCompare(first.trashedOn),
    );
  });

  protected restore({ id, title, warranty }: TrashedThing): void {
    if (warranty) {
      this.warrantyActionService.restore(id, title);
      return;
    }
    this.taskActionService.restore(id, title);
  }

  protected daysLeft({ purgedOn }: TrashedThing): number {
    const days = this.calendarDayService.daysBetween(this.todayService.today(), purgedOn);
    return Math.max(days, 0);
  }

  protected leftKey(thing: TrashedThing): string {
    return this.localFormatService.pluralKey('organizer.trash.left', this.daysLeft(thing));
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
    const emptying = concat(this.warrantyService.emptyTrash(), this.organizerService.emptyTrash());
    this.organizerSavingService.save(emptying, () =>
      this.toastService.show({ messageKey: 'organizer.toast.trashEmptied' }),
    );
  }
}
