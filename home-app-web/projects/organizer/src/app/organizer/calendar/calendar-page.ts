import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { TodayService } from '../dates/today.service';
import { QuickEntry } from '../quick/quick-entry';
import { TaskSearch } from '../shared/task-search';
import { TaskTextService } from '../shared/task-text.service';
import { LateTasks } from './late-tasks';
import { MonthCalendar } from './month-calendar';
import { ShownTaskService } from './shown-task.service';
import { TaskColumn } from './task-column';

export const DAY_STATS = ['late', 'today', 'week', 'undated'] as const;

@Component({
  selector: 'app-calendar-page',
  imports: [LateTasks, MonthCalendar, QuickEntry, TaskColumn, TaskSearch, TranslocoDirective],
  template: `
    <app-task-search />
    <ng-container *transloco="let t">
      <section class="hero">
        <h2 data-testid="today">{{ taskTextService.fullDay(todayService.today()) }}</h2>
        <div class="hero-stats">
          @for (stat of stats; track stat) {
            <div class="hero-stat" [attr.data-testid]="'stat-' + stat">
              <strong>{{ shownTaskService.counts()[stat] }}</strong>
              <span>{{ t('organizer.stat.' + stat) }}</span>
            </div>
          }
        </div>
      </section>
      <app-quick-entry />
      <div class="month-wrap">
        <div class="month-main">
          <app-month-calendar />
          <app-late-tasks />
        </div>
        <app-task-column />
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CalendarPage {
  protected readonly shownTaskService = inject(ShownTaskService);
  protected readonly todayService = inject(TodayService);
  protected readonly taskTextService = inject(TaskTextService);
  protected readonly stats = DAY_STATS;
}
