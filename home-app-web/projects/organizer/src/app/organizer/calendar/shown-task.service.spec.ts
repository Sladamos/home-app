import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { Completion, Task, TaskDue } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { TaskSearchService } from '../shared/task-search.service';
import { ShownTaskService } from './shown-task.service';

function task(title: string, due: TaskDue | null): Task {
  return {
    id: title,
    title,
    description: '',
    due,
    recurrence: null,
    reminder: null,
    schedule: null,
    nextDateIfDoneToday: null,
    nextTimeIfDoneNow: null,
    finished: false,
  };
}

describe('ShownTaskService', () => {
  const tasks = [
    task('Dentysta', { date: '2026-12-18', time: '10:30' }),
    task('Kran', null),
    task('Paczka', { date: '2026-12-17', time: '18:00' }),
    task('Filtr', { date: '2026-12-17', time: '' }),
    task('Apteka', { date: '2026-12-17', time: '09:00' }),
    task('Książka', { date: '2026-12-16', time: '' }),
    task('Prezent', { date: '2026-12-20', time: '' }),
    task('Pościel', { date: '2026-12-21', time: '' }),
  ];
  const completions: Completion[] = [
    {
      id: 'first',
      taskId: 'Pościel',
      doneOn: '2026-12-12',
      due: { date: '2026-12-10', time: '' },
      forgotten: false,
    },
    { id: 'second', taskId: 'Kran', doneOn: '2026-12-11', due: null, forgotten: false },
  ];
  let shownTaskService: ShownTaskService;
  let taskSearchService: TaskSearchService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        { provide: ClockService, useValue: { today: () => '2026-12-17' } },
        {
          provide: OrganizerService,
          useValue: {
            waitingTasks: signal(tasks),
            history: signal(completions),
            taskOf: (id: string) => tasks.find((found) => found.id === id),
          },
        },
      ],
    });
    shownTaskService = TestBed.inject(ShownTaskService);
    taskSearchService = TestBed.inject(TaskSearchService);
  });

  function namesOn(date: string): string[] {
    const day = shownTaskService.daysOf('2026-12').find((shown) => shown.date === date);
    return day?.tasks.map((shown) => shown.title) ?? [];
  }

  it('puts tasks on their days, first by the hour, those without one at the end', () => {
    expect(namesOn('2026-12-17')).toEqual(['Apteka', 'Paczka', 'Filtr']);
    expect(namesOn('2026-12-18')).toEqual(['Dentysta']);
  });

  it('keeps a done task on the day it was due, and an undated one on the day it was done', () => {
    const done = shownTaskService.daysOf('2026-12').flatMap((day) => day.done);

    expect(done.map(({ title, day }) => [title, day])).toEqual([
      ['Pościel', '2026-12-10'],
      ['Kran', '2026-12-11'],
    ]);
  });

  it('counts what is late, today, until Sunday and without a date', () => {
    expect(shownTaskService.counts()).toEqual({ late: 1, today: 3, week: 5, undated: 1 });
  });

  it('finds tasks without Polish letters and keeps the counts', () => {
    taskSearchService.query.set(' ksiazka ');

    expect(shownTaskService.tasks().map((found) => found.title)).toEqual(['Książka']);
    expect(shownTaskService.late()).toHaveLength(1);
    expect(shownTaskService.done()).toEqual([]);
    expect(shownTaskService.counts().today).toBe(3);

    taskSearchService.query.set('POŚCIEL');
    expect(shownTaskService.tasks()).toHaveLength(1);
    expect(shownTaskService.done()).toHaveLength(1);
  });
});
