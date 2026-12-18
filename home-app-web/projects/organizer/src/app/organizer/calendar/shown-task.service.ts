import { Injectable, computed, inject } from '@angular/core';
import { Completion, Task, TaskDue } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { CalendarDayService } from '../dates/calendar-day.service';
import { TodayService } from '../dates/today.service';
import { TaskSearchService } from '../shared/task-search.service';

export interface DoneTask extends Completion {
  readonly title: string;
  readonly day: string;
}

export interface CalendarDay {
  readonly date: string;
  readonly tasks: readonly Task[];
  readonly done: readonly DoneTask[];
}

const AFTER_EVERY_DAY = '9999-12-31';
const AFTER_EVERY_HOUR = '99:99';

@Injectable({ providedIn: 'root' })
export class ShownTaskService {
  private readonly organizerService = inject(OrganizerService);
  private readonly calendarDayService = inject(CalendarDayService);
  private readonly todayService = inject(TodayService);
  private readonly taskSearchService = inject(TaskSearchService);

  private readonly sorted = computed(() =>
    [...this.organizerService.waitingTasks()].sort(
      (first, second) =>
        this.placeOf(first.due).localeCompare(this.placeOf(second.due)) ||
        first.title.localeCompare(second.title),
    ),
  );

  readonly tasks = computed(() =>
    this.sorted().filter((task) => this.taskSearchService.matches(task.title)),
  );
  readonly done = computed<readonly DoneTask[]>(() =>
    this.organizerService
      .completions()
      .map((completion) => ({
        ...completion,
        title: this.organizerService.taskOf(completion.taskId)?.title ?? '',
        day: completion.due?.date ?? completion.doneOn,
      }))
      .filter((done) => this.taskSearchService.matches(done.title)),
  );
  readonly late = computed(() => this.tasks().filter((task) => this.isLate(task)));
  readonly undated = computed(() => this.tasks().filter((task) => !task.due));

  readonly counts = computed(() => {
    const today = this.todayService.today();
    const sunday = this.calendarDayService.sundayOf(today);
    const dates = this.sorted().map((task) => task.due?.date);
    return {
      late: dates.filter((date) => date && date < today).length,
      today: dates.filter((date) => date === today).length,
      week: dates.filter((date) => date && date >= today && date <= sunday).length,
      undated: dates.filter((date) => !date).length,
    };
  });

  daysOf(month: string): readonly CalendarDay[] {
    return this.calendarDayService.daysShownWith(month).map((date) => ({
      date,
      tasks: this.tasks().filter((task) => task.due?.date === date),
      done: this.done().filter((done) => done.day === date),
    }));
  }

  isLate({ due }: Task): boolean {
    return !!due && due.date < this.todayService.today();
  }

  private placeOf(due: TaskDue | null): string {
    return due ? `${due.date} ${due.time || AFTER_EVERY_HOUR}` : AFTER_EVERY_DAY;
  }
}
