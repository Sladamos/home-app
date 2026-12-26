import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE, ClockService } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { DebtRole } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { OperationFiltersService } from '../operations/operation-filters.service';
import { OperationTextService } from '../operations/operation-text.service';
import { DebtService } from './debt.service';
import { SettlementDraftService } from './settlement-draft.service';

const FUN = { kindId: 'fun', name: '', purpose: 'WANT', amount: 10000 };

function view(id: string, date: string, flow: object) {
  return { id, date, title: '', description: '', flow: { markers: [], parts: [], ...flow } };
}

const LOAN = view('loan', '2026-12-01', {
  type: 'LENT',
  amount: 30000,
  fromAccountId: 'cash',
  person: 'Paulina',
  dueDate: '2026-12-08',
});
const RETURNED = view('returned', '2026-12-03', {
  type: 'RETURNED',
  amount: 20000,
  toAccountId: 'bank',
  debtId: 'loan',
});
const CONVERTED = view('converted', '2026-12-01', {
  type: 'EXPENSE',
  amount: 10000,
  fromAccountId: 'cash',
  debtId: 'loan',
  parts: [FUN],
});
const BORROWED = view('borrowed', '2026-12-05', {
  type: 'BORROWED',
  amount: 15000,
  toAccountId: 'bank',
  person: 'Tomek',
});

const BOUGHT = view('bought', '2026-12-05', {
  type: 'BORROWED',
  amount: 12000,
  person: 'Paulina',
  shop: 'Rossmann',
  parts: [
    { ...FUN, name: 'Portfel', amount: 6000 },
    { ...FUN, name: 'Kawa', amount: 6000 },
  ],
});

describe('debts', () => {
  let debtService: DebtService;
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
    debtService = TestBed.inject(DebtService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function answerOperations(...operations: object[]): void {
    backend.expectOne('/api/finance/operations').flush(operations);
  }

  function load(...operations: object[]): void {
    TestBed.inject(FinanceService).load();
    backend.expectOne('/api/finance/accounts').flush([
      { id: 'bank', name: 'Konto', icon: 'bank', type: 'CURRENT', archived: false },
      { id: 'cash', name: 'Gotówka', icon: 'wallet', type: 'CASH', archived: false },
    ]);
    backend
      .expectOne('/api/finance/kinds')
      .flush([{ id: 'fun', name: 'Rozrywka', icon: 'film', purpose: 'WANT', archived: false }]);
    answerOperations(...operations);
    backend.expectOne('/api/finance/highlighted-kinds').flush({ mode: 'BIGGEST', kindIds: [] });
    backend.expectOne('/api/finance/assignments').flush([]);
    backend.expectOne('/api/finance/limits').flush({ want: null, kinds: [] });
    backend.expectOne('/api/finance/recurring-expenses').flush([]);
    backend.expectOne('/api/finance/recurring-incomes').flush([]);
    backend.expectOne('/api/finance/goals').flush([]);
    backend.expectOne('/api/finance/expense-templates').flush([]);
  }

  it('counts what is left and is late only until it is settled', () => {
    load(BORROWED, RETURNED, LOAN);

    const debt = debtService.debtOf('loan');
    expect(debt).toMatchObject({ settled: 20000, left: 10000, late: true });
    expect(debtService.open().map(({ loan }) => loan.id)).toEqual(['borrowed', 'loan']);
    expect(debtService.closed()).toEqual([]);

    load(RETURNED, LOAN, CONVERTED);

    expect(debtService.debtOf('loan')).toMatchObject({ left: 0, late: false, converted: true });
    expect(debtService.closed().map(({ loan }) => loan.id)).toEqual(['loan']);
  });

  it('does not count lent money twice when a part of it became an expense', () => {
    load(RETURNED, LOAN, CONVERTED);
    const operationFiltersService = TestBed.inject(OperationFiltersService);

    expect(operationFiltersService.outgoingFrom('cash')).toBe(30000);
    expect(operationFiltersService.spent()).toBe(10000);
    expect(operationFiltersService.income()).toBe(0);
    expect(operationFiltersService.countOf('ALL')).toBe(3);
  });

  it('hides a loan that became an expense as a whole from the operations', () => {
    const pizza = { ...CONVERTED, flow: { ...CONVERTED.flow, amount: 30000 } };
    load(LOAN, pizza);

    const shown = TestBed.inject(OperationFiltersService).matching();

    expect(shown.map((operation) => operation.id)).toEqual(['converted']);
  });

  it('finds a settlement by the person', () => {
    load(RETURNED, LOAN, BORROWED);
    const operationFiltersService = TestBed.inject(OperationFiltersService);

    operationFiltersService.search.set('paulina');

    expect(operationFiltersService.matching().map(({ id }) => id)).toEqual(['returned', 'loan']);
  });

  it('finds settlements by their kind, an expense made of a debt too', () => {
    const paidWithExpense = view('paid', '2026-12-06', {
      type: 'EXPENSE',
      amount: 10000,
      fromAccountId: 'bank',
      debtId: 'borrowed',
      parts: [FUN],
    });
    const groceries = view('groceries', '2026-12-07', {
      type: 'EXPENSE',
      amount: 10000,
      fromAccountId: 'bank',
      parts: [FUN],
    });
    load(groceries, paidWithExpense, BORROWED, RETURNED, LOAN, CONVERTED);
    const operationFiltersService = TestBed.inject(OperationFiltersService);
    const found = (debtRole: DebtRole) => {
      operationFiltersService.change({ debtRole });
      return operationFiltersService.matching().map(({ id }) => id);
    };

    expect(found('RETURNED')).toEqual(['returned', 'converted']);
    expect(found('PAID_BACK')).toEqual(['paid']);
    expect(found('LENT')).toEqual(['loan']);
    expect(found('BORROWED')).toEqual(['borrowed']);

    operationFiltersService.change({ debtRole: 'RETURNED', purpose: 'WANT' });
    expect(operationFiltersService.matching().map(({ id }) => id)).toEqual(['converted']);

    operationFiltersService.clear();
    expect(operationFiltersService.matching()).toHaveLength(6);
  });

  it('shows the direction of the money with a sign', () => {
    const paidBack = view('paid', '2026-12-06', {
      type: 'PAID_BACK',
      amount: 100,
      fromAccountId: 'bank',
      debtId: 'borrowed',
    });
    load(paidBack, BORROWED, RETURNED, LOAN, CONVERTED);
    const operationTextService = TestBed.inject(OperationTextService);
    const signs = TestBed.inject(FinanceService)
      .operations()
      .map((operation) => [operation.id, operationTextService.signOf(operation)]);

    expect(Object.fromEntries(signs)).toEqual({
      paid: '−',
      borrowed: '+',
      returned: '+',
      loan: '−',
      converted: '−',
    });
  });

  it('turns the whole rest of a loan into an expense of the day and account of the loan', () => {
    load(RETURNED, LOAN);
    const settlementDraftService = TestBed.inject(SettlementDraftService);
    const debt = debtService.debtOf('loan')!;
    const start = settlementDraftService.empty(debt);
    expect(start).toMatchObject({ type: 'RETURNED', amount: '100,00', toId: 'cash' });

    const chosen = { ...start, type: 'EXPENSE' as const };
    expect(Object.keys(settlementDraftService.errors(debt, chosen))).toEqual(['kind', 'purpose']);
    const parts = [{ ...chosen.parts[0], kindId: 'fun', purpose: 'WANT' as const }];
    const draft = { ...chosen, parts, amount: '1', date: '2026-12-12' };

    expect(settlementDraftService.errors(debt, draft)).toEqual({});
    expect(settlementDraftService.operation(debt, draft, 'id')).toMatchObject({
      type: 'EXPENSE',
      amount: 10000,
      date: '2026-12-01',
      fromId: 'cash',
      debtId: 'loan',
      person: '',
    });
  });

  it('splits the rest of a loan into products that must add up to it', () => {
    load(RETURNED, LOAN);
    const settlementDraftService = TestBed.inject(SettlementDraftService);
    const debt = debtService.debtOf('loan')!;
    const start = settlementDraftService.empty(debt);
    const product = { ...start.parts[0], kindId: 'fun', purpose: 'WANT' as const };
    const withAmounts = (...amounts: string[]) => ({
      ...start,
      type: 'EXPENSE' as const,
      several: true,
      parts: amounts.map((amount) => ({ ...product, amount })),
    });

    const partsError = (...amounts: string[]) =>
      settlementDraftService.errors(debt, withAmounts(...amounts)).parts;
    expect(partsError('60', '30')).toBe('finance.error.partsTooLittle');
    expect(partsError('60', '50')).toBe('finance.error.partsTooMuch');
    expect(partsError('60', '40')).toBeUndefined();
  });

  it('pays a borrowed loan back with at most what is left and not before it', () => {
    load(BORROWED);
    const settlementDraftService = TestBed.inject(SettlementDraftService);
    const debt = debtService.debtOf('borrowed')!;
    const start = settlementDraftService.empty(debt);
    expect(start).toMatchObject({ type: 'PAID_BACK', amount: '150,00', fromId: 'bank' });

    expect(settlementDraftService.errors(debt, { ...start, amount: '150,01' })).toEqual({
      amount: 'finance.error.debtLeft',
    });
    expect(settlementDraftService.errors(debt, { ...start, date: '2026-12-04' })).toEqual({
      date: 'finance.error.beforeLoan',
    });
    const parts = [{ ...start.parts[0], kindId: 'fun', purpose: 'WANT' as const, amount: '151' }];
    const spent = { ...start, type: 'EXPENSE' as const, parts };
    expect(settlementDraftService.errors(debt, { ...spent, several: true })).toEqual({
      parts: 'finance.error.debtLeft',
    });
    const partly = { ...spent, amount: '50', date: '2026-12-10', fromId: 'cash' };
    expect(settlementDraftService.operation(debt, partly, 'id')).toMatchObject({
      amount: 5000,
      date: '2026-12-10',
      fromId: 'cash',
      debtId: 'borrowed',
    });
  });

  it('lets an edited settlement use its own amount again', () => {
    load(RETURNED, LOAN, CONVERTED);
    const settlementDraftService = TestBed.inject(SettlementDraftService);

    const debt = debtService.withoutSettlement('loan', 'returned')!;
    const draft = settlementDraftService.of(debt.loan, debtService.debtOf('loan')!.settlements[0]);

    expect(debt.left).toBe(20000);
    expect(settlementDraftService.errors(debt, draft)).toEqual({});
  });

  it('reads the operations again after a settled loan was changed', () => {
    load(RETURNED, LOAN, CONVERTED);
    const financeService = TestBed.inject(FinanceService);
    const loan = financeService.operationOf('loan')!;
    const onSaved = vi.fn();

    financeService.saveOperation({ ...loan, date: '2026-12-02' }).subscribe(onSaved);
    backend.expectOne('/api/finance/operations/loan').flush({ ...LOAN, date: '2026-12-02' });
    expect(onSaved).not.toHaveBeenCalled();
    answerOperations(
      RETURNED,
      { ...LOAN, date: '2026-12-02' },
      { ...CONVERTED, date: '2026-12-02' },
    );

    expect(onSaved).toHaveBeenCalledOnce();
    expect(financeService.operationOf('converted')?.date).toBe('2026-12-02');
  });

  it('forgets a removed loan together with its settlements', () => {
    load(BORROWED, RETURNED, LOAN, CONVERTED);
    const financeService = TestBed.inject(FinanceService);

    financeService.removeOperation('loan').subscribe();
    backend.expectOne('/api/finance/operations/loan').flush(null);

    expect(financeService.operations().map(({ id }) => id)).toEqual(['borrowed']);
  });

  it('suggests every person once in the alphabetical order', () => {
    load(BORROWED, LOAN, { ...LOAN, id: 'second' });

    expect(debtService.people()).toEqual(['Paulina', 'Tomek']);
  });

  it('counts things bought for me as spending, not as money on an account', () => {
    const paidFromCash = view('cash-back', '2026-12-06', {
      type: 'PAID_BACK',
      amount: 10000,
      fromAccountId: 'cash',
      debtId: 'bought',
    });
    const paidFromBank = {
      ...paidFromCash,
      id: 'bank-back',
      flow: { ...paidFromCash.flow, amount: 2000, fromAccountId: 'bank' },
    };
    load(paidFromCash, paidFromBank, BOUGHT);
    const financeService = TestBed.inject(FinanceService);
    const operationTextService = TestBed.inject(OperationTextService);
    const operationFiltersService = TestBed.inject(OperationFiltersService);
    const bought = financeService.operationOf('bought')!;

    expect(debtService.debtOf('bought')).toMatchObject({ settled: 12000, left: 0 });
    expect(operationTextService.signOf(bought)).toBe('−');
    expect(operationTextService.detailsOf(bought)).toBe('Rossmann · Rozrywka');
    operationFiltersService.change({ kindId: 'fun' });
    expect(operationFiltersService.matching().map(({ id }) => id)).toEqual(['bought']);
    expect(financeService.paidInto('bank')).toBe(0);
  });

  it('pays things bought for me back from the main account by default', () => {
    load(BOUGHT);
    const settlementDraftService = TestBed.inject(SettlementDraftService);
    const debt = debtService.debtOf('bought')!;

    const start = settlementDraftService.empty(debt);

    expect(start).toMatchObject({ type: 'PAID_BACK', amount: '120,00', fromId: 'bank' });
    expect(settlementDraftService.errors(debt, start)).toEqual({});
  });
});
