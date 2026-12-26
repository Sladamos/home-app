import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { FinanceService } from '../data/finance.service';
import { OperationDraft, OperationDraftService, PartDraft } from './operation-draft.service';

describe('OperationDraftService', () => {
  let operationDraftService: OperationDraftService;
  let expense: OperationDraft;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
      ],
    });
    operationDraftService = TestBed.inject(OperationDraftService);
    TestBed.inject(FinanceService).load();
    const backend = TestBed.inject(HttpTestingController);
    backend.expectOne('/api/finance/accounts').flush([
      { id: 'cash', name: 'Gotówka', icon: 'wallet', type: 'CASH', archived: false },
      { id: 'bank', name: 'Konto', icon: 'bank', type: 'CURRENT', archived: false },
    ]);
    backend
      .expectOne('/api/finance/kinds')
      .flush([{ id: 'food', name: 'Jedzenie', icon: 'food', purpose: 'MUST', archived: false }]);
    backend.expectOne('/api/finance/operations').flush([]);
    backend.expectOne('/api/finance/highlighted-kinds').flush({ mode: 'BIGGEST', kindIds: [] });
    backend.expectOne('/api/finance/assignments').flush([]);
    backend.expectOne('/api/finance/limits').flush({ want: null, kinds: [] });
    backend.expectOne('/api/finance/recurring-expenses').flush([]);
    backend.expectOne('/api/finance/recurring-incomes').flush([]);
    backend.expectOne('/api/finance/goals').flush([]);
    backend.expectOne('/api/finance/expense-templates').flush([]);
    expense = {
      ...operationDraftService.empty('EXPENSE'),
      amount: '30',
      parts: [part({ kindId: 'food', purpose: 'MUST' })],
    };
  });

  function part(change: Partial<PartDraft>): PartDraft {
    return { ...operationDraftService.emptyPart(), ...change };
  }

  function food(amount: string): PartDraft {
    return part({ kindId: 'food', purpose: 'MUST', amount });
  }

  function withParts(...parts: PartDraft[]): OperationDraft {
    return { ...expense, several: true, parts };
  }

  it('starts from the first current account also when cash is first', () => {
    expect(expense.fromId).toBe('bank');
    expect(operationDraftService.empty('INCOME').toId).toBe('bank');
    expect(operationDraftService.empty('LENT').fromId).toBe('bank');
    expect(operationDraftService.empty('BORROWED').toId).toBe('bank');
  });

  it('keeps one amount as one item and needs no title', () => {
    const operation = operationDraftService.operation(expense, 'id');

    expect(operationDraftService.errors(expense)).toEqual({});
    expect(operation.amount).toBe(3000);
    expect(operation.parts).toEqual([{ kindId: 'food', name: '', purpose: 'MUST', amount: 3000 }]);
  });

  it('asks for the kind, the purpose and the amount of one expense', () => {
    const empty = operationDraftService.empty('EXPENSE');

    expect(operationDraftService.errors(empty)).toEqual({
      amount: 'finance.error.amount',
      kind: 'finance.choose',
      purpose: 'finance.choose',
    });
  });

  it('counts the amount of several products and skips the empty ones', () => {
    const draft = withParts(food('20,50'), food('9,50'), part({}));

    expect(operationDraftService.totalOf(draft)).toBe(3000);
    expect(operationDraftService.errors(draft)).toEqual({});
    const operation = operationDraftService.operation(draft, 'id');
    expect(operation.amount).toBe(3000);
    expect(operation.parts.map((saved) => saved.amount)).toEqual([2050, 950]);
  });

  it('refuses an unfinished product and a purchase without products', () => {
    const unfinished = [part({}), part({ name: 'Jogurty' }), food(''), food('x'), food('0')];

    for (const wrong of unfinished) {
      const draft = wrong.name || wrong.kindId ? withParts(food('20'), wrong) : withParts(wrong);
      expect(operationDraftService.errors(draft).parts).toBe('finance.error.parts');
    }
  });

  it('moves one amount to the products and their sum back', () => {
    const one = { ...expense, title: 'Jogurty' };

    const several = operationDraftService.withSeveral(one, true);
    expect(several.title).toBe('');
    expect(several.parts).toHaveLength(2);
    expect(several.parts[0]).toMatchObject({ kindId: 'food', name: 'Jogurty', amount: '30' });

    const added = { ...several, parts: [several.parts[0], food('12,50')] };
    const back = operationDraftService.withSeveral(added, false);
    expect(back.amount).toBe('42,50');
    expect(back.title).toBe('Jogurty');
    const { title, parts } = operationDraftService.withSeveral(back, true);
    expect({ title, parts }).toEqual({ title: '', parts: added.parts });
  });

  it('opens a saved expense the way it was written and loses nothing', () => {
    const one = operationDraftService.operation({ ...expense, title: 'Kino' }, 'id');
    const named = { ...one, parts: [{ ...one.parts[0], name: 'Bilety' }] };

    expect(operationDraftService.of(one)).toMatchObject({ several: false, title: 'Kino' });
    expect(operationDraftService.of({ ...named, title: '' })).toMatchObject({
      several: false,
      title: 'Bilety',
    });
    expect(operationDraftService.of(named)).toMatchObject({ several: true, title: 'Kino' });
    expect(operationDraftService.operation(operationDraftService.of(named), 'id')).toEqual(named);
  });

  it('refuses an income without an amount and a title', () => {
    const errors = operationDraftService.errors(operationDraftService.empty('INCOME'));

    expect(errors).toEqual({ amount: 'finance.error.amount', title: 'finance.error.title' });
  });

  it('refuses a transfer to the same account and allows one without a title', () => {
    const transfer = { ...operationDraftService.empty('TRANSFER'), amount: '10' };

    expect(operationDraftService.errors({ ...transfer, toId: 'bank' })).toEqual({
      to: 'finance.error.sameAccount',
    });
    expect(operationDraftService.errors({ ...transfer, toId: 'cash' })).toEqual({});
  });

  it('needs a person and a sensible due date for a loan', () => {
    const loan = { ...operationDraftService.empty('LENT'), amount: '10', date: '2026-12-09' };

    expect(operationDraftService.errors({ ...loan, dueDate: '2026-12-08' })).toEqual({
      person: 'finance.error.person',
      dueDate: 'finance.error.dueDate',
    });
    const complete = { ...loan, person: ' Ania ', dueDate: '2026-12-09' };
    expect(operationDraftService.errors(complete)).toEqual({});
    expect(operationDraftService.operation(complete, 'id')).toMatchObject({
      type: 'LENT',
      person: 'Ania',
      dueDate: '2026-12-09',
      fromId: 'bank',
      toId: null,
      parts: [],
    });
  });

  it('keeps things bought for me as a debt with products and without an account', () => {
    const borrowed = {
      ...operationDraftService.empty('BORROWED'),
      person: 'Paulina',
      bought: true,
    };
    const draft = { ...borrowed, several: true, parts: [food('60'), food('60'), part({})] };

    expect(operationDraftService.errors(draft)).toEqual({});
    const operation = operationDraftService.operation(draft, 'id');
    expect(operation).toMatchObject({ type: 'BORROWED', amount: 12000, toId: null, fromId: null });
    expect(operation.parts.map((saved) => saved.amount)).toEqual([6000, 6000]);
    expect(operationDraftService.of(operation)).toMatchObject({ bought: true, several: true });
    expect(operationDraftService.operation(operationDraftService.of(operation), 'id')).toEqual(
      operation,
    );
  });

  it('asks what was bought for me and keeps money borrowed on an account', () => {
    const borrowed = { ...operationDraftService.empty('BORROWED'), person: 'Paulina' };

    expect(operationDraftService.errors({ ...borrowed, bought: true })).toEqual({
      amount: 'finance.error.amount',
      kind: 'finance.choose',
      purpose: 'finance.choose',
    });
    const money = operationDraftService.operation({ ...borrowed, amount: '50' }, 'id');
    expect(money).toMatchObject({ toId: 'bank', parts: [], amount: 5000 });
    expect(operationDraftService.of(money).bought).toBe(false);
  });
});
