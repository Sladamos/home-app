import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { Reminder } from '../data/organizer-models';
import { TaskStart } from './organizer-dialog.service';
import { TaskDraft, TaskDraftService } from './task-draft.service';

const ON_THE_DAY: Reminder = { before: { count: 0, unit: 'DAY' }, every: null };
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
      reminder: { before: { count: 3, unit: 'WEEK' }, every: { count: 2, unit: 'DAY' } },
    },
    {
      ...UNDATED,
      due: { date: '2026-12-20', time: '18:00' },
      reminder: { before: { count: 3, unit: 'HOUR' }, every: { count: 10, unit: 'MINUTE' } },
    },
    { ...UNDATED, recurrence: { kind: 'AFTER_DONE', every: { count: 3, unit: 'MONTH' } } },
    {
      ...UNDATED,
      due: { date: '2026-12-20', time: '08:00' },
      recurrence: { kind: 'FIXED', every: { count: 3, unit: 'HOUR' }, quietAtNight: true },
      reminder: ON_THE_DAY,
    },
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

  it('waits out the night only with a repeat by the hour', () => {
    const hourly = draft({
      time: '08:00',
      recurrence: 'FIXED',
      fixedEvery: { count: '3', unit: 'HOUR' },
      quietAtNight: true,
    });
    const daily = { ...hourly, fixedEvery: { count: '1', unit: 'DAY' as const } };

    expect(taskDraftService.startOf(hourly).recurrence?.quietAtNight).toBe(true);
    expect(taskDraftService.startOf(daily).recurrence?.quietAtNight).toBeUndefined();
    expect(taskDraftService.empty().quietAtNight).toBe(false);
  });

  it('keeps a reminder important only while there is a reminder', () => {
    const important = draft({ important: true });

    expect(taskDraftService.startOf(important).reminder?.important).toBe(true);
    expect(taskDraftService.startOf({ ...important, reminder: 'NONE' }).reminder).toBeNull();
    expect(taskDraftService.startOf(draft({})).reminder?.important).toBeUndefined();
    expect(taskDraftService.draftOf(taskDraftService.startOf(important)).important).toBe(true);
    expect(taskDraftService.empty().important).toBe(false);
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
      { recurrence: 'AFTER_DONE', afterDoneEvery: { count: '12', unit: 'HOUR' } },
      { recurrence: 'organizer.error.hourOfTask' },
    ],
    [{ recurrence: 'FIXED', fixedEvery: { count: '12', unit: 'HOUR' }, time: '08:00' }, {}],
    [{ recurrence: 'AFTER_DONE', afterDoneEvery: { count: '12', unit: 'HOUR' }, dated: false }, {}],
    [
      { reminder: 'EARLIER', before: { count: '1000', unit: 'DAY' } },
      { reminder: 'organizer.error.count' },
    ],
    [
      { repeated: true, repeat: { count: '366', unit: 'DAY' } },
      { reminder: 'organizer.error.repeat' },
    ],
    [{ repeated: true, repeat: { count: '365', unit: 'DAY' } }, {}],
    [{ repeated: true, repeat: { count: '999', unit: 'HOUR' } }, {}],
    [
      { repeated: true, repeat: { count: '1000', unit: 'HOUR' } },
      { reminder: 'organizer.error.count' },
    ],
    [
      { repeated: true, repeat: { count: '4', unit: 'MINUTE' } },
      { reminder: 'organizer.error.tooOften' },
    ],
    [{ repeated: true, repeat: { count: '5', unit: 'MINUTE' } }, {}],
    [{ repeated: false, repeat: { count: '', unit: 'DAY' } }, {}],
    [{ reminder: 'NONE', repeated: true, repeat: { count: '', unit: 'DAY' } }, {}],
    [
      { reminder: 'EARLIER', before: { count: '3', unit: 'HOUR' } },
      { reminder: 'organizer.error.hourOfTask' },
    ],
    [{ reminder: 'EARLIER', before: { count: '3', unit: 'HOUR' }, time: '18:00' }, {}],
    [{ reminder: 'ON_THE_DAY', before: { count: '3', unit: 'HOUR' } }, {}],
    [
      { reminder: 'EARLIER', before: { count: '0', unit: 'MINUTE' }, time: '18:00' },
      { reminder: 'organizer.error.count' },
    ],
  ])('finds what is missing %#', (change, expected) => {
    expect(taskDraftService.errorsOf(draft(change))).toEqual(expected);
  });

  it('proposes a sensible number when the repeat is changed to minutes', () => {
    const daily = draft({ repeated: true, repeat: { count: '1', unit: 'DAY' } });
    const minutes = taskDraftService.withRepeat(daily, { count: '1', unit: 'MINUTE' });

    expect(minutes.repeat).toEqual({ count: '15', unit: 'MINUTE' });
    expect(taskDraftService.withRepeat(daily, { count: '20', unit: 'MINUTE' }).repeat.count).toBe(
      '20',
    );
    expect(taskDraftService.withRepeat(minutes, { count: '1', unit: 'MINUTE' }).repeat.count).toBe(
      '1',
    );
  });
});
