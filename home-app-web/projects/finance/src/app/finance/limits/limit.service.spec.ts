import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE, ClockService } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { ExpenseKind, MonthlyLimits } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { PeriodService } from '../period/period.service';
import { SummaryService } from '../summary/summary.service';
import { LimitService } from './limit.service';

function kind(id: string, archived = false): ExpenseKind {
  return { id, name: id, icon: 'food', purpose: 'WANT', archived };
}

const KINDS = [kind('toys'), kind('food'), kind('old', true)];

describe('limits of a period', () => {
  const monthlyLimits = signal<MonthlyLimits>({ want: null, kinds: [] });
  const spent = signal<Readonly<Record<string, number>>>({});
  let limitService: LimitService;
  let periodService: PeriodService;

  beforeEach(() => {
    monthlyLimits.set({ want: null, kinds: [] });
    spent.set({});
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: ClockService, useValue: { today: () => '2026-12-12' } },
        {
          provide: FinanceService,
          useValue: { monthlyLimits, kindOf: (id: string) => KINDS.find((own) => own.id === id) },
        },
        {
          provide: SummaryService,
          useValue: {
            spentByKind: () =>
              KINDS.filter(({ id }) => spent()[id]).map((own) => ({
                kind: own,
                amount: spent()[own.id],
              })),
            spentByPurpose: () => [
              { purpose: 'MUST', amount: 999999 },
              { purpose: 'WANT', amount: spent()['WANT'] ?? 0 },
            ],
          },
        },
      ],
    });
    limitService = TestBed.inject(LimitService);
    periodService = TestBed.inject(PeriodService);
  });

  function limitToys(amount: number): void {
    monthlyLimits.set({ want: null, kinds: [{ kindId: 'toys', amount }] });
  }

  it('shows nothing for kinds without a limit', () => {
    spent.set({ toys: 100, food: 100, WANT: 200 });
    expect(limitService.uses()).toEqual([]);

    limitToys(30000);
    expect(limitService.uses().map((use) => use.kind?.id)).toEqual(['toys']);
    expect(limitService.monthlyLimitOf('toys')).toBe(30000);
    expect(limitService.monthlyLimitOf('food')).toBeNull();
  });

  it.each([
    [0, 'FINE'],
    [23999, 'FINE'],
    [24000, 'CLOSE'],
    [30000, 'CLOSE'],
    [30001, 'EXCEEDED'],
  ])('tells the state after spending %i of 30000', (amount, state) => {
    limitToys(30000);
    spent.set({ toys: amount });

    expect(limitService.uses()[0]).toMatchObject({ limit: 30000, spent: amount, state });
  });

  it.each([
    ['MONTH', 30000],
    ['QUARTER', 90000],
    ['HALF_YEAR', 180000],
    ['YEAR', 360000],
  ] as const)('grows with the period: %s', (unit, limit) => {
    limitToys(30000);
    periodService.choose(periodService.containing(unit, '2026-12-12'));

    expect(limitService.uses()[0].limit).toBe(limit);
  });

  it('counts a range by its days', () => {
    limitToys(31000);
    periodService.choose({ unit: 'RANGE', from: '2026-12-01', to: '2026-12-10' });
    expect(limitService.uses()[0].limit).toBe(10000);

    periodService.choose({ unit: 'RANGE', from: '2026-11-16', to: '2026-12-31' });
    expect(limitService.uses()[0].limit).toBe(15500 + 31000);
  });

  it('limits all wants together with single kinds, the most used first', () => {
    monthlyLimits.set({
      want: 100000,
      kinds: [
        { kindId: 'food', amount: 100000 },
        { kindId: 'old', amount: 1000 },
        { kindId: 'removed', amount: 1000 },
      ],
    });
    spent.set({ food: 10000, old: 2000, WANT: 50000 });

    expect(limitService.uses().map((use) => [use.kind?.id ?? 'WANT', use.state])).toEqual([
      ['old', 'EXCEEDED'],
      ['WANT', 'FINE'],
      ['food', 'FINE'],
    ]);
  });
});
