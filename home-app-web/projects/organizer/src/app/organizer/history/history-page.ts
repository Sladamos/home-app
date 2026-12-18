import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { DoneTask, ShownTaskService } from '../calendar/shown-task.service';
import { CalendarDayService } from '../dates/calendar-day.service';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { TaskSearch } from '../shared/task-search';
import { TaskSearchService } from '../shared/task-search.service';
import { TaskTextService } from '../shared/task-text.service';

@Component({
  selector: 'app-history-page',
  imports: [AppIcon, TaskSearch, TranslocoDirective],
  template: `
    <app-task-search />
    <ng-container *transloco="let t">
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
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class HistoryPage {
  private readonly shownTaskService = inject(ShownTaskService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly localFormatService = inject(LocalFormatService);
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
