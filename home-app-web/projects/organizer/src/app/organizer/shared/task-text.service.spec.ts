import { provideHttpClient } from '@angular/common/http';
import { provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { translationTesting } from '../../../testing/translation-testing';
import { Recurrence, ScheduledTiming } from '../data/organizer-models';
import { TaskTextService } from './task-text.service';

const UNDATED: ScheduledTiming = { due: null, recurrence: null, reminder: null, schedule: null };

describe('TaskTextService', () => {
  let taskTextService: TaskTextService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ClockService, useValue: { today: () => '2026-12-17' } },
      ],
    });
    taskTextService = TestBed.inject(TaskTextService);
  });

  function repeated(kind: Recurrence['kind'], count: number, unit: string): ScheduledTiming {
    const recurrence = { kind, every: { count, unit } } as Recurrence;
    return { ...UNDATED, due: { date: '2026-12-18', time: '' }, recurrence };
  }

  it.each([
    ['2026-12-16', 'wczoraj'],
    ['2026-12-17', 'dziś'],
    ['2026-12-18', 'jutro'],
    ['2026-12-19', 'pojutrze'],
    ['2026-12-24', 'czw., 24 grudnia'],
    ['2027-01-10', 'niedz., 10 stycznia 2027'],
  ])('names the day %s', (date, expected) => {
    expect(taskTextService.day(date)).toBe(expected);
  });

  it('adds the hour to the due date only when there is one', () => {
    expect(taskTextService.due({ date: '2026-12-18', time: '10:30' })).toBe('jutro, 10:30');
    expect(taskTextService.due({ date: '2026-12-18', time: '' })).toBe('jutro');
    expect(taskTextService.due(null)).toBe('Bez daty');
  });

  it('tells how long ago it was', () => {
    expect(taskTextService.daysAgo('2026-12-17')).toBe('dziś');
    expect(taskTextService.daysAgo('2026-12-16')).toBe('wczoraj');
    expect(taskTextService.daysAgo('2026-12-05')).toBe('12 dni temu');
  });

  it.each([
    [repeated('FIXED', 1, 'WEEK'), 'co tydzień, piątek'],
    [repeated('FIXED', 2, 'MONTH'), 'co 2 miesiące, 18. dnia'],
    [repeated('FIXED', 1, 'YEAR'), 'co rok, 18 grudnia'],
    [repeated('AFTER_DONE', 1, 'DAY'), 'codziennie od zrobienia'],
    [repeated('AFTER_DONE', 5, 'WEEK'), 'co 5 tygodni od zrobienia'],
    [repeated('FIXED', 12, 'HOUR'), 'co 12 godzin'],
    [repeated('AFTER_DONE', 12, 'HOUR'), 'co 12 godzin od zrobienia'],
    [UNDATED, 'jednorazowe'],
  ])('describes how often %#', (timing, expected) => {
    expect(taskTextService.recurrence(timing)).toBe(expected);
  });

  it('says that a task repeated by the hour waits out the night', () => {
    const night = repeated('FIXED', 3, 'HOUR');
    const quiet = { ...night, recurrence: { ...night.recurrence!, quietAtNight: true } };

    expect(taskTextService.recurrence(quiet)).toBe('co 3 godziny, nie w nocy');
  });

  it('names the day of the schedule and not of a task moved once', () => {
    const moved = {
      ...repeated('FIXED', 1, 'MONTH'),
      schedule: { date: '2027-02-28', dayOfMonth: 31 },
    };

    expect(taskTextService.recurrence(moved)).toBe('co miesiąc, 31. dnia');
  });

  it('tells when it will remind', () => {
    const due = { date: '2026-12-20', time: '18:00' };
    const twoDays = { count: 2, unit: 'DAY' } as const;
    const onTheDay = { count: 0, unit: 'DAY' } as const;

    expect(
      taskTextService.reminder({
        ...UNDATED,
        due,
        reminder: { before: twoDays, every: null },
      }),
    ).toBe('jutro o 08:00');
    expect(
      taskTextService.reminder({
        ...UNDATED,
        due,
        reminder: { before: onTheDay, every: null },
      }),
    ).toBe('niedz., 20 grudnia o 18:00');
    expect(
      taskTextService.reminder({
        ...UNDATED,
        due,
        reminder: { before: twoDays, every: { count: 1, unit: 'DAY' } },
      }),
    ).toBe('jutro o 08:00, potem codziennie aż do zrobienia');
  });

  it('tells that an important reminder rings on the phone', () => {
    const due = { date: '2026-12-20', time: '18:00' };
    const onTheDay = { count: 0, unit: 'DAY' } as const;

    expect(
      taskTextService.reminder({
        ...UNDATED,
        due,
        reminder: { before: onTheDay, every: null, important: true },
      }),
    ).toBe('niedz., 20 grudnia o 18:00, ważne: telefon dzwoni');
  });

  it('says that the reminder has passed unless it repeats', () => {
    const due = { date: '2026-12-15', time: '' };
    const before = { count: 0, unit: 'DAY' } as const;

    expect(
      taskTextService.reminder({ ...UNDATED, due, reminder: { before, every: null } }),
    ).toContain('(już było)');
    expect(
      taskTextService.reminder({
        ...UNDATED,
        due,
        reminder: { before, every: { count: 2, unit: 'DAY' } },
      }),
    ).not.toContain('(już było)');
  });

  it('describes the reminder of a task that waits for a date', () => {
    const before = { count: 5, unit: 'DAY' } as const;

    expect(taskTextService.reminder({ ...UNDATED, reminder: { before, every: null } })).toBe(
      '5 dni przed terminem',
    );
    expect(taskTextService.reminder(UNDATED)).toBe('bez przypomnienia');
  });

  it('tells the hour of a reminder that comes some hours before', () => {
    const due = { date: '2026-12-20', time: '18:00' };
    const before = { count: 3, unit: 'HOUR' } as const;

    expect(taskTextService.reminder({ ...UNDATED, due, reminder: { before, every: null } })).toBe(
      'niedz., 20 grudnia o 15:00',
    );
    expect(
      taskTextService.reminder({
        ...UNDATED,
        due,
        reminder: { before, every: { count: 1, unit: 'HOUR' } },
      }),
    ).toBe('niedz., 20 grudnia o 15:00, potem co godzinę aż do zrobienia');
    expect(
      taskTextService.reminder({
        ...UNDATED,
        due: { date: '2026-12-18', time: '00:20' },
        reminder: { before: { count: 45, unit: 'MINUTE' }, every: { count: 10, unit: 'MINUTE' } },
      }),
    ).toBe('dziś o 23:35, potem co 10 minut aż do zrobienia');
  });

  it('counts hours from the due time also when the hour is not known yet', () => {
    const before = { count: 3, unit: 'HOUR' } as const;

    expect(
      taskTextService.reminder({
        ...UNDATED,
        due: { date: '2026-12-20', time: '' },
        reminder: { before, every: null },
      }),
    ).toBe('3 godziny przed terminem');
  });
});
