import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { Reminder } from '../data/organizer-models';
import { TaskStart } from './organizer-dialog.service';
import { TaskDraft, TaskDraftService } from './task-draft.service';

const ON_THE_DAY: Reminder = { before: { count: 0, unit: 'DAY' }, repeatEveryDays: null };
const UNDATED: TaskStart = {
  title: 'Kran',
  description: '',
  due: null,
  recurrence: null,
  reminder: null,
};

describe('TaskDraftService', () => {
  let taskDraftService: TaskDraftService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [{ provide: ClockService, useValue: { today: () => '2026-12-17' } }],
    });
    taskDraftService = TestBed.inject(TaskDraftService);
  });

  function draft(change: Partial<TaskDraft>): TaskDraft {
    return { ...taskDraftService.empty(), title: 'Kran', ...change };
  }

  it('starts a new task today with a reminder on the day', () => {
    const { due, recurrence, reminder } = taskDraftService.startOf(draft({}));

    expect(due).toEqual({ date: '2026-12-17', time: '' });
    expect(recurrence).toBeNull();
    expect(reminder).toEqual(ON_THE_DAY);
  });

  it.each<TaskStart>([
    { ...UNDATED },
    { ...UNDATED, due: { date: '2026-12-20', time: '18:00' }, reminder: ON_THE_DAY },
    { ...UNDATED, due: { date: '2026-12-20', time: '' } },
    {
      ...UNDATED,
      due: { date: '2026-12-20', time: '' },
      recurrence: { kind: 'FIXED', every: { count: 2, unit: 'MONTH' } },
      reminder: { before: { count: 3, unit: 'WEEK' }, repeatEveryDays: 2 },
    },
    { ...UNDATED, recurrence: { kind: 'AFTER_DONE', every: { count: 3, unit: 'MONTH' } } },
    {
      ...UNDATED,
      recurrence: { kind: 'FIXED', every: { count: 1, unit: 'YEAR' } },
      reminder: ON_THE_DAY,
    },
  ])('gives back an unchanged task %#', (task) => {
    const unchanged = taskDraftService.startOf(taskDraftService.draftOf(task));

    expect(unchanged).toEqual(task);
  });

  it('reminds on the day when an undated task gets a date', () => {
    const dated = { ...taskDraftService.draftOf(UNDATED), dated: true, date: '2026-12-20' };

    expect(taskDraftService.startOf(dated).reminder).toEqual(ON_THE_DAY);
  });

  it('forgets the date and the reminder of a one-off task without a date', () => {
    const undated = draft({ dated: false, date: '2026-12-20', reminder: 'EARLIER' });

    const { due, reminder } = taskDraftService.startOf(undated);

    expect(due).toBeNull();
    expect(reminder).toBeNull();
  });

  it('cuts spaces around what was written', () => {
    const { title, description } = taskDraftService.startOf(
      draft({ title: '  Kran ', description: ' łazienka\n' }),
    );

    expect(title).toBe('Kran');
    expect(description).toBe('łazienka');
  });

  it.each<[Partial<TaskDraft>, object]>([
    [{}, {}],
    [{ title: '  ' }, { title: 'organizer.error.title' }],
    [{ date: '' }, { due: 'organizer.error.date' }],
    [{ dated: false, date: '' }, {}],
    [
      { recurrence: 'FIXED', fixedEvery: { count: '0', unit: 'MONTH' } },
      { recurrence: 'organizer.error.count' },
    ],
    [
      { recurrence: 'AFTER_DONE', afterDoneEvery: { count: '1.5', unit: 'DAY' } },
      { recurrence: 'organizer.error.count' },
    ],
    [{ recurrence: 'NONE', fixedEvery: { count: '', unit: 'MONTH' } }, {}],
    [
      { reminder: 'EARLIER', before: { count: '1000', unit: 'DAY' } },
      { reminder: 'organizer.error.count' },
    ],
    [{ repeated: true, repeatDays: '366' }, { reminder: 'organizer.error.repeat' }],
    [{ repeated: false, repeatDays: '' }, {}],
    [{ reminder: 'NONE', repeated: true, repeatDays: '' }, {}],
  ])('finds what is missing %#', (change, expected) => {
    expect(taskDraftService.errorsOf(draft(change))).toEqual(expected);
  });
});
