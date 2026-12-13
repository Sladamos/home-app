import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { Goal } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { GoalService } from './goal.service';

function goal(change: Partial<Goal> = {}): Goal {
  return {
    id: 'car',
    name: 'Auto',
    target: 120000,
    startDate: '2026-12-01',
    deadline: '',
    entries: [],
    ...change,
  };
}

const entry = (amount: number) => ({ id: crypto.randomUUID(), amount, date: '2026-12-10' });

describe('GoalService', () => {
  const goals = signal<readonly Goal[]>([]);
  let goalService: GoalService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        { provide: FinancePlanService, useValue: { goals } },
        { provide: ClockService, useValue: { today: () => '2026-12-12' } },
      ],
    });
    goalService = TestBed.inject(GoalService);
  });

  function progressOf(change: Partial<Goal>) {
    goals.set([goal(change)]);
    return goalService.of('car');
  }

  it('counts what is put aside and what is missing', () => {
    expect(progressOf({ entries: [entry(20000), entry(10000)] })).toMatchObject({
      saved: 30000,
      missing: 90000,
      share: 25,
      perMonth: null,
      late: false,
    });
  });

  it.each([
    ['2027-12-12', 10000],
    ['2027-12-13', 9231],
    ['2026-12-12', 120000],
    ['2026-12-31', 120000],
  ])('spreads the missing money over the months until %s', (deadline, perMonth) => {
    expect(progressOf({ deadline })?.perMonth).toBe(perMonth);
  });

  it('counts months from the start of a goal which has not started yet', () => {
    expect(progressOf({ startDate: '2027-01-01', deadline: '2027-07-01' })?.perMonth).toBe(20000);
  });

  it('warns after the deadline only when money is missing', () => {
    expect(progressOf({ deadline: '2026-12-11' })).toMatchObject({ late: true, perMonth: null });
    expect(progressOf({ deadline: '2026-12-11', entries: [entry(120000)] })?.late).toBe(false);
  });

  it('does not go over the whole and puts reached goals at the end', () => {
    const reached = goal({ id: 'bike', entries: [entry(150000)] });
    goals.set([reached, goal()]);

    expect(goalService.progresses().map((progress) => progress.goal.id)).toEqual(['car', 'bike']);
    expect(goalService.of('bike')).toMatchObject({ missing: 0, share: 100, saved: 150000 });
  });
});
