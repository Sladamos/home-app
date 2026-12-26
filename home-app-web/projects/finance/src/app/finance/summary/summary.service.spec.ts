import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE, ClockService } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { FinanceService } from '../data/finance.service';
import { PeriodService } from '../period/period.service';
import { SummaryService } from './summary.service';

function view(id: string, flow: object, date = '2026-12-05') {
  return { id, date, title: '', description: '', flow: { markers: [], parts: [], ...flow } };
}

const SALARY = view('salary', { type: 'INCOME', amount: 500000, toAccountId: 'bank' });
const SHOPPING = view('shopping', {
  type: 'EXPENSE',
  amount: 350000,
  fromAccountId: 'bank',
  parts: [
    { kindId: 'food', name: '', purpose: 'MUST', amount: 300000 },
    { kindId: 'fun', name: '', purpose: 'WANT', amount: 50000 },
  ],
});
const SAVING = view('saving', {
  type: 'TRANSFER',
  amount: 100000,
  fromAccountId: 'bank',
  toAccountId: 'savings',
});
const WITHDRAWAL = view('withdrawal', {
  type: 'TRANSFER',
  amount: 20000,
  fromAccountId: 'bank',
  toAccountId: 'cash',
});
const LOAN = view('loan', {
  type: 'LENT',
  amount: 10000,
  fromAccountId: 'cash',
  person: 'Paulina',
});

describe('summary of a period', () => {
  let summaryService: SummaryService;
  let financeService: FinanceService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: ClockService, useValue: { today: () => '2026-12-12' } },
      ],
    });
    summaryService = TestBed.inject(SummaryService);
    financeService = TestBed.inject(FinanceService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function load(operations: object[], assignments: object[] = []): void {
    financeService.load();
    const account = (id: string, type: string) => ({
      id,
      type,
      name: id,
      icon: 'bank',
      archived: false,
    });
    backend
      .expectOne('/api/finance/accounts')
      .flush([account('bank', 'CURRENT'), account('cash', 'CASH'), account('savings', 'SAVINGS')]);
    backend.expectOne('/api/finance/kinds').flush([
      { id: 'fun', name: 'Rozrywka', icon: 'film', purpose: 'WANT', archived: false },
      { id: 'food', name: 'Jedzenie', icon: 'food', purpose: 'MUST', archived: true },
      { id: 'gift', name: 'Prezenty', icon: 'gift', purpose: 'WANT', archived: false },
    ]);
    backend.expectOne('/api/finance/operations').flush(operations);
    backend.expectOne('/api/finance/highlighted-kinds').flush({ mode: 'BIGGEST', kindIds: [] });
    backend.expectOne('/api/finance/assignments').flush(assignments);
    backend.expectOne('/api/finance/limits').flush({ want: null, kinds: [] });
    backend.expectOne('/api/finance/recurring-expenses').flush([]);
    backend.expectOne('/api/finance/recurring-incomes').flush([]);
    backend.expectOne('/api/finance/goals').flush([]);
    backend.expectOne('/api/finance/expense-templates').flush([]);
  }

  function assignment(id: string, date: string, amount: number) {
    return { id, date, amount, accountId: 'bank', purpose: 'MUST' };
  }

  it('lowers the expenses of the month in which the money came back', () => {
    const refund = view('refund', {
      type: 'REFUND',
      amount: 60000,
      toAccountId: 'cash',
      expenseId: 'shopping',
      parts: [{ kindId: 'fun', name: '', purpose: 'WANT', amount: 60000 }],
    });
    load([SHOPPING, refund]);

    expect(summaryService.sums().spent).toBe(290000);
    expect(summaryService.spentOnKind('fun')).toBe(-10000);
    expect(summaryService.spentByKind().map(({ kind }) => kind.id)).toEqual(['food']);
    expect(summaryService.poolsOfAccount('cash')).toEqual({
      MUST: 0,
      WANT: 60000,
      UNKNOWN: 0,
      total: 60000,
    });
  });

  it('splits what is left into purposes, separately for accounts and cash', () => {
    load([SALARY, SHOPPING, SAVING, WITHDRAWAL, LOAN]);

    const pools = summaryService.accountPools();

    expect(pools.map(({ account }) => account.id)).toEqual(['bank', 'cash']);
    expect(pools[0].pools).toEqual({ MUST: -300000, WANT: -50000, UNKNOWN: 380000, total: 30000 });
    expect(pools[1].pools).toEqual({ MUST: 0, WANT: 0, UNKNOWN: 10000, total: 10000 });
    expect(summaryService.pools()).toEqual({
      MUST: -300000,
      WANT: -50000,
      UNKNOWN: 390000,
      total: 40000,
    });
    expect(summaryService.sums()).toEqual({
      income: 500000,
      spent: 350000,
      saved: 100000,
      left: 40000,
    });
  });

  it('moves assigned money between purposes without changing the total', () => {
    load([SALARY, SHOPPING], [assignment('december', '2026-12-31', 300000)]);

    expect(summaryService.pools()).toEqual({
      MUST: 0,
      WANT: -50000,
      UNKNOWN: 200000,
      total: 150000,
    });
  });

  it('counts an assignment in its month and in longer periods with that month', () => {
    const november = assignment('november', '2026-11-30', 100);
    const december = assignment('december', '2026-12-01', 1000);
    load([SALARY], [november, december]);
    const periodService = TestBed.inject(PeriodService);

    expect(summaryService.poolsOfAccount('bank').MUST).toBe(1000);
    expect(summaryService.assignmentsOf('bank').map(({ id }) => id)).toEqual(['december']);

    periodService.choose(periodService.containing('QUARTER', '2026-12-12'));

    expect(summaryService.poolsOfAccount('bank').MUST).toBe(1100);
    expect(summaryService.assignmentsOf('bank').map(({ id }) => id)).toEqual([
      'december',
      'november',
    ]);
    expect(summaryService.assignmentsOf('cash')).toEqual([]);
  });

  it('keeps a loan that became an expense in the pool of the expense only', () => {
    const pizza = view('pizza', {
      type: 'EXPENSE',
      amount: 10000,
      fromAccountId: 'cash',
      debtId: 'loan',
      parts: [{ kindId: 'fun', name: '', purpose: 'WANT', amount: 10000 }],
    });
    load([LOAN, pizza]);

    expect(summaryService.pools()).toEqual({ MUST: 0, WANT: -10000, UNKNOWN: 0, total: -10000 });
  });

  it('splits income and expenses, with kinds that are archived already', () => {
    const gift = view('gift', {
      type: 'INCOME',
      amount: 7000,
      toAccountId: 'cash',
      purpose: 'WANT',
    });
    load([SALARY, SHOPPING, gift]);

    expect(summaryService.incomeByPurpose()).toEqual([
      { purpose: 'MUST', amount: 0 },
      { purpose: 'WANT', amount: 7000 },
      { purpose: 'SAVED', amount: 0 },
      { purpose: 'LENT', amount: 0 },
      { purpose: 'UNKNOWN', amount: 500000 },
    ]);
    expect(summaryService.spentByPurpose()).toEqual([
      { purpose: 'MUST', amount: 300000 },
      { purpose: 'WANT', amount: 50000 },
    ]);
    expect(summaryService.spentByKind().map(({ kind, amount }) => [kind.id, amount])).toEqual([
      ['food', 300000],
      ['fun', 50000],
    ]);
  });

  it('counts income assigned later as must or want, never more than came in', () => {
    const assignment = (id: string, purpose: string, amount: number, date = '2026-12-10') => ({
      id,
      accountId: 'bank',
      purpose,
      amount,
      date,
    });
    load(
      [SALARY],
      [
        assignment('flat', 'MUST', 200000),
        assignment('fun', 'WANT', 100000),
        assignment('earlier', 'WANT', 999, '2026-11-10'),
      ],
    );

    expect(summaryService.incomeByPurpose()).toEqual([
      { purpose: 'MUST', amount: 200000 },
      { purpose: 'WANT', amount: 100000 },
      { purpose: 'SAVED', amount: 0 },
      { purpose: 'LENT', amount: 0 },
      { purpose: 'UNKNOWN', amount: 200000 },
    ]);
  });

  it('moves no more than the unknown income', () => {
    load(
      [SALARY],
      [{ id: 'a', accountId: 'bank', purpose: 'WANT', amount: 900000, date: '2026-12-10' }],
    );

    expect(summaryService.incomeByPurpose()).toEqual([
      { purpose: 'MUST', amount: 0 },
      { purpose: 'WANT', amount: 500000 },
      { purpose: 'SAVED', amount: 0 },
      { purpose: 'LENT', amount: 0 },
      { purpose: 'UNKNOWN', amount: 0 },
    ]);
  });

  it('shows money put aside and lent as its own part of the income and of what went out', () => {
    load(
      [SALARY, SHOPPING, SAVING, WITHDRAWAL, LOAN],
      [{ id: 'a', accountId: 'bank', purpose: 'MUST', amount: 200000, date: '2026-12-10' }],
    );

    expect(summaryService.incomeByPurpose()).toEqual([
      { purpose: 'MUST', amount: 200000 },
      { purpose: 'WANT', amount: 0 },
      { purpose: 'SAVED', amount: 100000 },
      { purpose: 'LENT', amount: 10000 },
      { purpose: 'UNKNOWN', amount: 190000 },
    ]);
    expect(summaryService.outgoingByPurpose()).toEqual([
      { purpose: 'MUST', amount: 300000 },
      { purpose: 'WANT', amount: 50000 },
      { purpose: 'SAVED', amount: 100000 },
      { purpose: 'LENT', amount: 10000 },
      { purpose: 'UNSPENT', amount: 40000 },
    ]);
  });

  it('leaves nothing unspent when more went out than came in', () => {
    load([SHOPPING], []);

    expect(summaryService.outgoingByPurpose().at(-1)).toEqual({ purpose: 'UNSPENT', amount: 0 });
  });

  it('forgets a loan given back in the same month', () => {
    const returned = view('returned', {
      type: 'RETURNED',
      amount: 10000,
      toAccountId: 'cash',
      person: 'Paulina',
      debtId: 'loan',
    });
    load([SALARY, LOAN, returned]);

    const lent = summaryService.incomeByPurpose().find(({ purpose }) => purpose === 'LENT');
    expect(lent?.amount).toBe(0);
    expect(summaryService.incomeByPurpose().at(-1)).toEqual({ purpose: 'UNKNOWN', amount: 500000 });
  });

  it('frees money given back or taken from savings in a later month', () => {
    const returned = view('returned', {
      type: 'RETURNED',
      amount: 10000,
      toAccountId: 'cash',
      person: 'Paulina',
      debtId: 'loan',
    });
    const takenOut = view('taken-out', {
      type: 'TRANSFER',
      amount: 30000,
      fromAccountId: 'savings',
      toAccountId: 'bank',
    });
    load([returned, takenOut]);

    expect(summaryService.incomeByPurpose()).toEqual([
      { purpose: 'MUST', amount: 0 },
      { purpose: 'WANT', amount: 0 },
      { purpose: 'SAVED', amount: 0 },
      { purpose: 'LENT', amount: 0 },
      { purpose: 'UNKNOWN', amount: 40000 },
    ]);
  });

  it('puts aside no more than the unknown income', () => {
    const bigSaving = { ...SAVING, flow: { ...SAVING.flow, amount: 450000 } };
    load(
      [SALARY, bigSaving, LOAN],
      [{ id: 'a', accountId: 'bank', purpose: 'MUST', amount: 100000, date: '2026-12-10' }],
    );

    expect(summaryService.incomeByPurpose()).toEqual([
      { purpose: 'MUST', amount: 100000 },
      { purpose: 'WANT', amount: 0 },
      { purpose: 'SAVED', amount: 400000 },
      { purpose: 'LENT', amount: 0 },
      { purpose: 'UNKNOWN', amount: 0 },
    ]);
  });

  it('compares with the period before and only when something happened in it', () => {
    const november = view(
      'november',
      { type: 'INCOME', amount: 100, toAccountId: 'bank' },
      '2026-11-30',
    );
    load([SALARY, november]);
    const periodService = TestBed.inject(PeriodService);

    expect(summaryService.previousSums()).toEqual({ income: 100, spent: 0, saved: 0, left: 100 });

    periodService.choose({ unit: 'RANGE', from: '2026-12-01', to: '2026-12-10' });
    expect(summaryService.previousSums()?.income).toBe(100);

    periodService.choose({ unit: 'RANGE', from: '2026-12-02', to: '2026-12-02' });
    expect(summaryService.previousSums()).toBeNull();

    periodService.shift(-1);
    periodService.choose(periodService.containing('MONTH', '2026-11-30'));
    expect(summaryService.previousSums()).toBeNull();
  });

  it('pays things bought for me back from the purposes of the things', () => {
    const bought = view('bought', {
      type: 'BORROWED',
      amount: 12000,
      person: 'Paulina',
      parts: [
        { kindId: 'food', name: 'Kawa', purpose: 'MUST', amount: 3000 },
        { kindId: 'fun', name: 'Portfel', purpose: 'WANT', amount: 9000 },
      ],
    });
    const paidBack = (id: string, amount: number, fromAccountId: string) =>
      view(id, { type: 'PAID_BACK', amount, fromAccountId, debtId: 'bought' }, '2026-12-06');
    load([
      SALARY,
      bought,
      paidBack('from-cash', 10000, 'cash'),
      paidBack('from-bank', 2000, 'bank'),
    ]);

    expect(summaryService.poolsOfAccount('cash')).toEqual({
      MUST: -2500,
      WANT: -7500,
      UNKNOWN: 0,
      total: -10000,
    });
    expect(summaryService.poolsOfAccount('bank')).toEqual({
      MUST: -500,
      WANT: -1500,
      UNKNOWN: 500000,
      total: 498000,
    });
    expect(summaryService.sums().spent).toBe(12000);
  });

  it('pays money borrowed back from the unknown money', () => {
    const borrowed = view('borrowed', {
      type: 'BORROWED',
      amount: 10000,
      toAccountId: 'cash',
      person: 'Tomek',
    });
    const paidBack = view('paid', {
      type: 'PAID_BACK',
      amount: 4000,
      fromAccountId: 'cash',
      debtId: 'borrowed',
    });
    load([borrowed, paidBack]);

    expect(summaryService.poolsOfAccount('cash')).toEqual({
      MUST: 0,
      WANT: 0,
      UNKNOWN: 6000,
      total: 6000,
    });
  });

  it('is empty without operations', () => {
    load([]);

    const pools = summaryService.accountPools();
    expect(pools.map(({ account, pools: { total } }) => [account.id, total])).toEqual([
      ['bank', 0],
      ['cash', 0],
    ]);
    expect(summaryService.pools().total).toBe(0);
    expect(summaryService.previousSums()).toBeNull();
  });
});
