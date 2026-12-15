import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { FinanceApiService } from './finance-api.service';
import { FinancePlanService } from './finance-plan.service';

const API = '/api/finance';

function expense(id: string, nextDate: string) {
  const plan = { startDate: '2026-01-10', dayOfMonth: 10, nextDate };
  return {
    id,
    title: id,
    amount: 5000,
    accountId: 'bank',
    kindId: 'bills',
    purpose: 'MUST',
    ...plan,
  };
}

function income(id: string, nextDate: string) {
  const plan = { startDate: '2026-01-10', dayOfMonth: 10, nextDate };
  return { id, title: id, amount: 900000, accountId: 'bank', source: 'SALARY', ...plan };
}

describe('FinancePlanService', () => {
  let financePlanService: FinancePlanService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: ClockService, useValue: { today: () => '2026-03-10' } },
      ],
    });
    financePlanService = TestBed.inject(FinancePlanService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function load(expenses: object[], incomes: object[]): void {
    financePlanService.refresh().subscribe();
    backend.expectOne(`${API}/recurring-expenses`).flush(expenses);
    backend.expectOne(`${API}/recurring-incomes`).flush(incomes);
    backend.expectOne(`${API}/goals`).flush([]);
    backend.expectOne(`${API}/expense-templates`).flush([]);
  }

  it('waits for a check of every month that came, the oldest first, and not of later ones', () => {
    load(
      [
        expense('Czynsz', '2026-03-10'),
        expense('Prąd', '2026-02-28'),
        expense('Gaz', '2026-03-11'),
      ],
      [income('Wypłata', '2026-03-01')],
    );

    expect(financePlanService.waitingMonths()).toEqual([
      {
        type: 'EXPENSE',
        id: 'Prąd',
        title: 'Prąd',
        amount: 5000,
        accountId: 'bank',
        date: '2026-02-28',
      },
      {
        type: 'INCOME',
        id: 'Wypłata',
        title: 'Wypłata',
        amount: 900000,
        accountId: 'bank',
        date: '2026-03-01',
      },
      {
        type: 'EXPENSE',
        id: 'Czynsz',
        title: 'Czynsz',
        amount: 5000,
        accountId: 'bank',
        date: '2026-03-10',
      },
    ]);
    expect(financePlanService.waitingMonthOf('Gaz')).toBeUndefined();
  });

  it('has nothing to check without recurring operations', () => {
    load([], []);

    expect(financePlanService.waitingMonths()).toEqual([]);
  });

  it('books and skips the month of a waiting income at its own address', () => {
    load([], [income('Wypłata', '2026-03-01')]);
    const [waiting] = financePlanService.waitingMonths();
    const financeApiService = TestBed.inject(FinanceApiService);

    financeApiService.bookMonth(waiting, { date: '2026-03-02', amount: 910000 }).subscribe();
    financeApiService.skipMonth(waiting).subscribe();

    const booked = backend.expectOne(`${API}/recurring-incomes/Wypłata/booked-months/2026-03`);
    expect(booked.request.method).toBe('PUT');
    expect(booked.request.body).toEqual({ date: '2026-03-02', amount: 910000 });
    booked.flush(null);
    const skipped = backend.expectOne(`${API}/recurring-incomes/Wypłata/skipped-months/2026-03`);
    expect(skipped.request.method).toBe('PUT');
    skipped.flush(null);
  });
});
