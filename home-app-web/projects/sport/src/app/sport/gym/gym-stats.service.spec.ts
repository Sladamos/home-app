import { TestBed } from '@angular/core/testing';
import { PlanDay, PlanExercise, TrainingPlan, Workout, WorkoutSet } from '../data/sport-models';
import { GymStatsService } from './gym-stats.service';

const BENCH = 'bench';
const PLANK = 'plank';

function sets(...pairs: readonly [number, number][]): readonly WorkoutSet[] {
  return pairs.map(([count, weightGrams]) => ({ count, weightGrams }));
}

function workout(id: string, day: string, name: string, bench: readonly WorkoutSet[]): Workout {
  const exercises = [{ exerciseId: BENCH, sets: bench }];
  return { id, day, name, durationSeconds: 3600, note: '', exercises };
}

function target(exerciseId: string, change: Partial<PlanExercise> = {}): PlanExercise {
  const base = { exerciseId, sets: 3, countFrom: 5, countTo: 6, countStep: 1 };
  return { ...base, weightStepGrams: 2500, ...change };
}

function day(name: string, weekday: PlanDay['weekday']): PlanDay {
  return { name, weekday, exercises: [target(BENCH)] };
}

const PLAN: TrainingPlan = {
  id: 'plan',
  name: 'PPL',
  active: true,
  days: [day('Nogi', 'FRIDAY'), day('Push', 'MONDAY'), day('Pull', 'WEDNESDAY')],
};

describe('GymStatsService', () => {
  let gymStatsService: GymStatsService;

  beforeEach(() => {
    gymStatsService = TestBed.inject(GymStatsService);
  });

  it('estimates the one rep max and adds up the volume in kilograms', () => {
    const done = workout('a', '2026-12-21', 'Push', sets([5, 60000], [5, 70000]));

    expect(gymStatsService.oneRepMaxGrams({ count: 6, weightGrams: 60000 })).toBe(72000);
    expect(gymStatsService.volumeKilograms(done)).toBe(650);
    expect(gymStatsService.setCount(done)).toBe(2);
  });

  it('adds weight once every planned set reached the top of the range', () => {
    const last = workout('a', '2026-12-21', 'Push', sets([6, 70000], [6, 70000], [7, 67500]));
    const older = workout('b', '2026-12-14', 'Push', sets([5, 65000]));

    const suggestion = gymStatsService.suggestion(target(BENCH), [older, last], 'WEIGHTED');

    expect(suggestion).toEqual({ count: 5, weightGrams: 72500, up: true, last: last.exercises[0] });
  });

  it('keeps the weight while a set or a whole set is missing', () => {
    const short = workout('a', '2026-12-21', 'Push', sets([6, 70000], [5, 70000], [6, 70000]));
    const fewer = workout('b', '2026-12-22', 'Push', sets([6, 70000], [6, 70000]));

    expect(gymStatsService.suggestion(target(BENCH), [short], 'WEIGHTED')).toMatchObject({
      count: 5,
      weightGrams: 70000,
      up: false,
    });
    expect(gymStatsService.suggestion(target(BENCH), [fewer], 'WEIGHTED').up).toBe(false);
  });

  it('adds to the count of an exercise without weight', () => {
    const plank = target(PLANK, { countFrom: 60, countTo: 90, countStep: 10, weightStepGrams: 0 });
    const held = (seconds: number[]): Workout => ({
      ...workout('a', '2026-12-21', 'Nogi', []),
      exercises: [{ exerciseId: PLANK, sets: seconds.map((count) => ({ count, weightGrams: 0 })) }],
    });

    expect(gymStatsService.suggestion(plank, [held([90, 95, 100])], 'TIMED')).toMatchObject({
      count: 100,
      weightGrams: 0,
      up: true,
    });
    expect(gymStatsService.suggestion(plank, [held([90, 80, 90])], 'TIMED')).toMatchObject({
      count: 90,
      up: false,
    });
  });

  it('starts from the bottom of the range without an earlier workout', () => {
    expect(gymStatsService.suggestion(target(BENCH), [], 'WEIGHTED')).toEqual({
      count: 5,
      weightGrams: null,
      up: false,
      last: null,
    });
  });

  it('picks the next plan day not done this week', () => {
    const doneMonday = [workout('a', '2026-12-21', 'push', sets([5, 60000]))];

    expect(gymStatsService.nextPlanDay(PLAN, doneMonday, '2026-12-21')).toEqual({
      day: PLAN.days[2],
      date: '2026-12-23',
      late: false,
    });
    expect(gymStatsService.nextPlanDay(PLAN, [], '2026-12-24')).toEqual({
      day: PLAN.days[0],
      date: '2026-12-25',
      late: false,
    });
  });

  it('brings back a missed day and starts the next week once all are done', () => {
    const someDone = [workout('a', '2026-12-25', 'Nogi', sets([5, 60000]))];
    const allDone = ['Push', 'Pull', 'Nogi'].map((name, index) =>
      workout(name, `2026-12-2${index + 1}`, name, sets([5, 60000])),
    );

    expect(gymStatsService.nextPlanDay(PLAN, someDone, '2026-12-26')).toEqual({
      day: PLAN.days[1],
      date: '2026-12-26',
      late: true,
    });
    expect(gymStatsService.nextPlanDay(PLAN, allDone, '2026-12-26')).toEqual({
      day: PLAN.days[1],
      date: '2026-12-28',
      late: false,
    });
    expect(gymStatsService.nextPlanDay({ ...PLAN, days: [] }, [], '2026-12-26')).toBeNull();
  });

  it('counts the full weeks before this one', () => {
    const week = (monday: string): Workout[] =>
      ['Push', 'Pull', 'Nogi'].map((name) => workout(name + monday, monday, name, []));
    const workouts = [
      ...week('2026-12-14'),
      ...week('2026-12-07'),
      workout('x', '2026-11-30', 'Push', []),
      ...week('2026-11-23'),
    ];

    expect(gymStatsService.fullWeeksInARow(PLAN, workouts, '2026-12-23')).toBe(2);
    expect(gymStatsService.fullWeeksInARow(PLAN, [], '2026-12-23')).toBe(0);
  });

  it('adds up twelve weeks of volume in tonnes', () => {
    const workouts = [
      workout('a', '2026-12-21', 'Push', sets([10, 100000])),
      workout('b', '2026-12-26', 'Pull', sets([10, 50000])),
      workout('c', '2026-12-14', 'Push', sets([4, 125000])),
    ];

    const weeks = gymStatsService.weeks(workouts, '2026-12-27');

    expect(weeks).toHaveLength(12);
    expect(weeks.at(-1)).toEqual({ weekStart: '2026-12-21', tonnes: 1.5 });
    expect(weeks.at(-2)).toEqual({ weekStart: '2026-12-14', tonnes: 0.5 });
  });

  it('finds the records of each exercise and its history oldest first', () => {
    const workouts = [
      workout('new', '2026-12-21', 'Push', sets([8, 70000], [3, 80000])),
      workout('old', '2026-12-14', 'Push', sets([5, 75000])),
    ];

    expect(gymStatsService.recordOf(BENCH, workouts)).toEqual({
      best: { count: 8, weightGrams: 70000, day: '2026-12-21' },
      heaviestGrams: 80000,
      longestCount: 8,
      sets: 3,
    });
    expect(gymStatsService.recordOf(PLANK, workouts)).toBeNull();
    expect(gymStatsService.historyOf(BENCH, workouts).map((entry) => entry.day)).toEqual([
      '2026-12-14',
      '2026-12-21',
    ]);
    expect(gymStatsService.historyOf(BENCH, workouts)[1]).toMatchObject({
      oneRepMaxGrams: 88667,
      volumeKilograms: 800,
    });
  });

  it('finds the last time and the best set before a workout', () => {
    const workouts = [
      workout('new', '2026-12-21', 'Push', sets([5, 80000])),
      workout('old', '2026-12-14', 'Push', sets([5, 75000])),
    ];

    expect(gymStatsService.lastOf(BENCH, workouts, 'new')?.sets).toEqual(sets([5, 75000]));
    expect(gymStatsService.lastOf(BENCH, workouts, null)?.sets).toEqual(sets([5, 80000]));
    expect(gymStatsService.bestOneRepMaxGrams(BENCH, workouts, 'new')).toBe(87500);
    expect(gymStatsService.bestOneRepMaxGrams(PLANK, workouts, null)).toBe(0);
  });
});
