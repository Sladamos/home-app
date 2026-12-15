import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ToastService } from '@home-app/shell';
import { TranslocoService } from '@jsverse/transloco';
import { translationTesting } from '../../../testing/translation-testing';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { Account, Operation } from './finance-models';
import { FinanceService } from './finance.service';

const BANK = { id: 'bank', name: 'Konto', icon: 'bank', type: 'CURRENT', archived: false } as const;
const CASH = {
  id: 'cash',
  name: 'Gotówka',
  icon: 'wallet',
  type: 'CASH',
  archived: false,
} as const;
const BONDS: Account = {
  id: 'bonds',
  name: 'Obligacje',
  icon: 'chart',
  type: 'INVESTMENT',
  archived: false,
};
const FOOD = {
  id: 'food',
  name: 'Jedzenie',
  icon: 'food',
  purpose: 'MUST',
  archived: false,
} as const;
const SAVING: Operation = {
  id: 'saving',
  type: 'TRANSFER',
  date: '2026-12-02',
  title: '',
  description: '',
  amount: 100000,
  fromId: 'bank',
  toId: 'bonds',
  purpose: 'UNKNOWN',
  source: 'OTHER',
  shop: '',
  markers: [],
  parts: [],
  person: '',
  dueDate: '',
  debtId: null,
  expenseId: null,
};
const SAVING_VIEW = {
  id: 'saving',
  date: '2026-12-02',
  title: '',
  description: '',
  flow: {
    type: 'TRANSFER',
    amount: 100000,
    fromAccountId: 'bank',
    toAccountId: 'bonds',
    markers: [],
    parts: [],
  },
};

describe('FinanceService', () => {
  let financeService: FinanceService;
  let financeSavingService: FinanceSavingService;
  let backend: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    financeService = TestBed.inject(FinanceService);
    financeSavingService = TestBed.inject(FinanceSavingService);
    backend = TestBed.inject(HttpTestingController);
  });

  afterEach(() => backend.verify());

  function answerLoading(): void {
    backend.expectOne('/api/finance/accounts').flush([BANK, CASH, BONDS]);
    backend.expectOne('/api/finance/kinds').flush([FOOD]);
    backend.expectOne('/api/finance/operations').flush([SAVING_VIEW]);
    backend.expectOne('/api/finance/highlighted-kinds').flush({ mode: 'BIGGEST', kindIds: [] });
    backend.expectOne('/api/finance/assignments').flush([]);
    backend.expectOne('/api/finance/limits').flush({ want: null, kinds: [] });
    backend.expectOne('/api/finance/recurring-expenses').flush([]);
    backend.expectOne('/api/finance/recurring-incomes').flush([]);
    backend.expectOne('/api/finance/goals').flush([]);
    backend.expectOne('/api/finance/expense-templates').flush([]);
  }

  function load(): void {
    financeService.load();
    answerLoading();
  }

  function shownToast(): string | undefined {
    return TestBed.inject(ToastService).current()?.messageKey;
  }

  it('loads everything the pages need', () => {
    expect(financeService.loading()).toBe('LOADING');

    load();

    expect(financeService.loading()).toBe('READY');
    expect(financeService.operations()).toEqual([SAVING]);
    expect(financeService.paidInto('bonds')).toBe(100000);
    expect(financeService.kinds()).toEqual([FOOD]);
  });

  it('says that loading failed and can be repeated', () => {
    financeService.load();
    backend.expectOne('/api/finance/accounts').flush(null, { status: 500, statusText: 'Error' });
    backend.match(() => true);

    expect(financeService.loading()).toBe('FAILED');

    load();

    expect(financeService.loading()).toBe('READY');
  });

  it('calls cash in the chosen language', () => {
    load();

    TestBed.inject(TranslocoService).setActiveLang('en');

    expect(financeService.accountOf('cash')?.name).toBe('Cash');
  });

  it('inserts a new operation and shows it before the others of the day', () => {
    load();
    const added = { ...SAVING, id: 'added' };
    const onSaved = vi.fn();

    financeSavingService.save(financeService.saveOperation(added), onSaved);
    const request = backend.expectOne('/api/finance/operations/added');

    expect(request.request.method).toBe('PUT');
    expect(request.request.body.flow).toEqual({
      type: 'TRANSFER',
      amount: 100000,
      fromAccountId: 'bank',
      toAccountId: 'bonds',
    });
    expect(onSaved).not.toHaveBeenCalled();

    request.flush({ ...SAVING_VIEW, id: 'added' });

    expect(onSaved).toHaveBeenCalledOnce();
    expect(financeService.operations().map((operation) => operation.id)).toEqual([
      'added',
      'saving',
    ]);
  });

  it('patches a known operation in place', () => {
    load();

    financeSavingService.save(financeService.saveOperation(SAVING), vi.fn());
    const request = backend.expectOne('/api/finance/operations/saving');
    request.flush({ ...SAVING_VIEW, title: 'Obligacje' });

    expect(request.request.method).toBe('PATCH');
    expect(financeService.operations().map((operation) => operation.title)).toEqual(['Obligacje']);
  });

  it('keeps the form open and explains why nothing was saved', () => {
    load();
    const onSaved = vi.fn();

    financeSavingService.save(financeService.saveAccount({ ...BONDS, name: 'Konto' }), onSaved);
    backend
      .expectOne('/api/finance/accounts/bonds')
      .flush(
        { messageKey: 'finance.account.nameTaken' },
        { status: 422, statusText: 'Unprocessable' },
      );

    expect(onSaved).not.toHaveBeenCalled();
    expect(shownToast()).toBe('finance.account.nameTaken');
    expect(financeService.accountOf('bonds')?.name).toBe('Obligacje');
    expect(financeSavingService.saving()).toBe(false);
  });

  it('does not send the same change twice', () => {
    load();
    const saving = financeService.saveAccount(BONDS);

    financeSavingService.save(saving, vi.fn());
    financeSavingService.save(saving, vi.fn());

    backend.expectOne('/api/finance/accounts/bonds').flush(BONDS);
  });

  it('moves an account at once and puts it back when the order was not saved', () => {
    load();
    const order = () => financeService.accounts().map((account) => account.id);

    financeSavingService.save(financeService.moveAccount('cash', 'bank'), vi.fn());
    const request = backend.expectOne('/api/finance/accounts/order');

    expect(request.request.body).toEqual({ accountIds: ['cash', 'bank', 'bonds'] });
    expect(order()).toEqual(['cash', 'bank', 'bonds']);

    request.error(new ProgressEvent('error'));

    expect(order()).toEqual(['bank', 'cash', 'bonds']);
    expect(shownToast()).toBe('finance.error.offline');
  });

  it('brings a removed account back to its place', () => {
    load();
    financeSavingService.save(financeService.removeAccount('bank'), vi.fn());
    backend.expectOne('/api/finance/accounts/bank').flush(null);
    expect(financeService.accountOf('bank')).toBeUndefined();

    const order = ['bank', 'cash', 'bonds'];
    financeSavingService.save(financeService.bringBackAccount(BANK, order), vi.fn());
    const insert = backend.expectOne('/api/finance/accounts/bank');
    insert.flush(BANK);
    backend.expectOne('/api/finance/accounts/order').flush(null);

    expect(insert.request.method).toBe('PUT');
    expect(financeService.accounts().map((account) => account.id)).toEqual(order);
  });

  it('reads everything again after a deposit ended', () => {
    load();
    const onSaved = vi.fn();
    const ending = financeService.endDeposit({
      depositId: 'bonds',
      transferId: 'transfer',
      interestId: 'interest',
      toId: 'bank',
      amount: 102517,
      interest: 2517,
      date: '2026-12-10',
      interestTitle: 'Odsetki',
    });

    financeSavingService.save(ending, onSaved);
    const request = backend.expectOne('/api/finance/accounts/bonds/deposit-end');
    request.flush(null);
    answerLoading();

    expect(request.request.body).toEqual({
      transferId: 'transfer',
      interestId: 'interest',
      toAccountId: 'bank',
      returnedAmount: 102517,
      interest: 2517,
      date: '2026-12-10',
      interestTitle: 'Odsetki',
    });
    expect(onSaved).toHaveBeenCalledOnce();
  });
});
