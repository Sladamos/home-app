import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE, ClockService } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { ExpenseKind, Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { PeriodService } from '../period/period.service';
import { ChartService, FEES_KIND_ID } from './chart.service';

const KIND_IDS = ['a', 'b', 'c', 'd', 'e', 'f', 'g'];

function expense(date: string, amount: number, kindId = 'a'): Operation {
  return {
    id: crypto.randomUUID(),
    type: 'EXPENSE',
    date,
    title: '',
    description: '',
    amount,
    fromId: 'bank',
    toId: null,
    purpose: 'UNKNOWN',
    source: 'OTHER',
    shop: '',
    markers: [],
    parts: [{ kindId, name: '', purpose: 'MUST', amount }],
    person: '',
    dueDate: '',
    debtId: null,
    expenseId: null,
  };
}

describe('charts of the summary', () => {
  const operations = signal<Operation[]>([]);
  let chartService: ChartService;
  let periodService: PeriodService;

  beforeEach(() => {
    operations.set([]);
    const kinds: ExpenseKind[] = KIND_IDS.map((id) => ({
      id,
      name: id,
      icon: 'food',
      purpose: 'MUST',
      archived: false,
    }));
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: ClockService, useValue: { today: () => '2026-12-12' } },
        {
          provide: FinanceService,
          useValue: {
            operations,
            kinds: () => kinds,
            accounts: () => [],
            assignments: () => [],
            savingsOf: () => 0,
          },
        },
      ],
    });
    chartService = TestBed.inject(ChartService);
    periodService = TestBed.inject(PeriodService);
  });

  it('gives the five biggest kinds their own slices and joins the rest', () => {
    operations.set(KIND_IDS.map((id, index) => expense('2026-12-01', 1000 - index * 100, id)));

    const slices = chartService.kindSlices();

    expect(slices.map(({ key }) => key)).toEqual(['a', 'b', 'c', 'd', 'e', 'rest']);
    expect(slices[5].amount).toBe(500 + 400);
    expect(slices[5].start + slices[5].share).toBeCloseTo(100);
    expect(chartService.kindRows()).toHaveLength(7);
  });

  it('shows six months up to today and the whole year for a year', () => {
    operations.set([expense('2026-07-31', 100), expense('2026-12-01', 300)]);

    expect(chartService.months().map(({ month, spent }) => [month, spent])).toEqual([
      [7, 100],
      [8, 0],
      [9, 0],
      [10, 0],
      [11, 0],
      [12, 300],
    ]);

    periodService.choose(periodService.containing('YEAR', '2026-12-12'));
    expect(chartService.months().map(({ month }) => month)).toEqual([
      1, 2, 3, 4, 5, 6, 7, 8, 9, 10, 11, 12,
    ]);
  });

  it('shows all twelve recent months and six for fewer recent months', () => {
    periodService.choose(periodService.recent(12));
    expect(chartService.months().map(({ year, month }) => `${year}-${month}`)).toEqual([
      '2026-1',
      '2026-2',
      '2026-3',
      '2026-4',
      '2026-5',
      '2026-6',
      '2026-7',
      '2026-8',
      '2026-9',
      '2026-10',
      '2026-11',
      '2026-12',
    ]);

    periodService.choose(periodService.recent(3));
    expect(chartService.months().map(({ month }) => month)).toEqual([7, 8, 9, 10, 11, 12]);
  });

  it('reaches into the year before', () => {
    periodService.choose(periodService.containing('MONTH', '2026-02-01'));

    expect(chartService.months().map(({ year, month }) => `${year}-${month}`)).toEqual([
      '2025-9',
      '2025-10',
      '2025-11',
      '2025-12',
      '2026-1',
      '2026-2',
    ]);
  });

  it('adds expenses day by day and stops at today', () => {
    operations.set([
      expense('2026-11-30', 500),
      expense('2026-12-02', 100),
      expense('2026-12-02', 50),
      expense('2026-12-12', 10),
    ]);

    const days = chartService.runningDays();

    expect(days).toHaveLength(31);
    expect(days[0]).toEqual({ date: '2026-12-01', current: 0, previous: 0 });
    expect(days[1].current).toBe(150);
    expect(days[11].current).toBe(160);
    expect(days[12].current).toBeNull();
    expect(days[29].previous).toBe(500);
    expect(days[30].previous).toBeNull();
  });

  it('keeps the days of a longer previous month and an expense planned ahead', () => {
    operations.set([expense('2026-12-20', 10)]);
    expect(chartService.runningDays()[19].current).toBe(10);
    expect(chartService.runningDays()[20].current).toBeNull();
    expect(chartService.runningDays()[0].previous).toBeNull();

    periodService.choose(periodService.containing('MONTH', '2026-11-01'));
    const days = chartService.runningDays();
    expect(days).toHaveLength(31);
    expect(days[30].date).toBeNull();
    expect(days[30].current).toBeNull();
  });

  it('leaves fees out of the days when asked', () => {
    operations.set([
      expense('2026-12-01', 200000, FEES_KIND_ID),
      expense('2026-12-02', 3000),
      {
        ...expense('2026-12-03', 0),
        parts: [
          { kindId: FEES_KIND_ID, name: '', purpose: 'MUST', amount: 5000 },
          { kindId: 'a', name: '', purpose: 'MUST', amount: 700 },
        ],
      },
    ]);
    expect(chartService.runningDays()[2].current).toBe(208700);

    chartService.withoutFees.set(true);

    const days = chartService.runningDays();
    expect(days[0].current).toBe(0);
    expect(days[1].current).toBe(3000);
    expect(days[2].current).toBe(3700);
  });

  it('puts the highest point at four fifths of the chart', () => {
    expect(chartService.scaleOf([])).toBe(200);
    expect(chartService.scaleOf([100])).toBe(200);
    expect(chartService.scaleOf([3000])).toBe(3750);
    expect(chartService.scaleOf([500000, 354000])).toBe(625000);
    expect(chartService.scaleOf([201000])).toBe(251250);
    expect(chartService.scaleOf([850000])).toBe(1062500);
  });

  it('is empty without expenses', () => {
    expect(chartService.kindSlices()).toEqual([]);
    expect(chartService.kindRows()).toEqual([]);
  });
});
