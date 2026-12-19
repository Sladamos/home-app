import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { DoneTask, ShownTaskService } from '../calendar/shown-task.service';
import { OrganizerService } from '../data/organizer.service';
import { CalendarDayService } from '../dates/calendar-day.service';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { TaskSearch } from '../shared/task-search';
import { TaskSearchService } from '../shared/task-search.service';
import { TaskTextService } from '../shared/task-text.service';
import { HistoryActionService } from './history-action.service';

@Component({
  selector: 'app-history-page',
  imports: [AppIcon, TaskSearch, TranslocoDirective],
  template: `
    <app-task-search />
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('organizer.side.history') }}</h2>
        @if (organizerService.history().length) {
          <button
            type="button"
            class="btn danger"
            data-testid="clear-history"
            (click)="organizerDialogService.clearHistory()"
          >
            <app-icon name="trash" />{{ t('organizer.history.clear') }}
          </button>
        }
      </div>
      @for (day of days(); track day.date) {
        <h3 class="day">{{ taskTextService.day(day.date) }}</h3>
        <div class="rows">
          @for (done of day.done; track done.id) {
            <div class="row-card" data-testid="history-item">
              <button
                type="button"
                class="open"
                (click)="organizerDialogService.openCompletion(done.id)"
              >
                <b>{{ done.title }}</b>
                <span class="meta">
                  <span>{{
                    done.due
                      ? t('organizer.history.due', { when: taskTextService.due(done.due) })
                      : t('organizer.undated')
                  }}</span>
                  @if (daysLate(done); as count) {
                    <span>{{ t(lateKey(count), { count }) }}</span>
                  }
                </span>
              </button>
              <app-icon class="done-mark" name="check" />
              <button
                type="button"
                class="icon-btn forget"
                data-testid="forget"
                [attr.title]="t('organizer.history.forget')"
                [attr.aria-label]="t('organizer.history.forgetNamed', { title: done.title })"
                [disabled]="organizerSavingService.saving()"
                (click)="historyActionService.forget(done)"
              >
                <app-icon name="trash" />
              </button>
            </div>
          }
        </div>
      } @empty {
        <div class="empty" data-testid="history-empty">
          @if (taskSearchService.searched(); as query) {
            {{ t('organizer.history.nothingFound', { query }) }}
          } @else {
            {{ t('organizer.history.empty') }}
          }
        </div>
      }
    </ng-container>
  `,
  styles: `
    .forget {
      flex: none;
      border-color: transparent;
      background: transparent;
      color: var(--muted);
    }
    .forget:hover,
    .forget:focus-visible {
      color: var(--danger);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HistoryPage {
  private readonly shownTaskService = inject(ShownTaskService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly localFormatService = inject(LocalFormatService);
  protected readonly organizerService = inject(OrganizerService);
  protected readonly historyActionService = inject(HistoryActionService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly taskSearchService = inject(TaskSearchService);
  protected readonly taskTextService = inject(TaskTextService);

  protected readonly days = computed(() => {
    const done = this.shownTaskService.done();
    const dates = [...new Set(done.map((task) => task.doneOn))];
    return dates.map((date) => ({ date, done: done.filter((task) => task.doneOn === date) }));
  });

  protected daysLate({ due, doneOn }: DoneTask): number {
    const days = due ? this.calendarDayService.daysBetween(due.date, doneOn) : 0;
    return Math.max(days, 0);
  }

  protected lateKey(count: number): string {
    return this.localFormatService.pluralKey('organizer.history.lateBy', count);
  }
}
