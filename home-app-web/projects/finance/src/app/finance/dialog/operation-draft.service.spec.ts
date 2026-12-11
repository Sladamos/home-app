import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { FinanceService } from '../data/finance.service';
import { OperationDraft, OperationDraftService } from './operation-draft.service';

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
    expense = { ...operationDraftService.empty('EXPENSE'), title: 'Kaufland', amount: '30' };
  });

  function withParts(...amounts: string[]): OperationDraft {
    const parts = amounts.map((amount) => ({ ...operationDraftService.emptyPart(), amount }));
    return { ...expense, parts };
  }

  it('starts from the first current account also when cash is first', () => {
    expect(expense.fromId).toBe('bank');
    expect(operationDraftService.empty('INCOME').toId).toBe('bank');
  });

  it('gives the only item the whole amount', () => {
    const operation = operationDraftService.operation(expense, 'id');

    expect(operationDraftService.errors(expense)).toEqual({});
    expect(operation.parts.map((part) => part.amount)).toEqual([3000]);
  });

  it('gives the empty item what is left', () => {
    const draft = withParts('20,50', '');

    expect(operationDraftService.errors(draft)).toEqual({});
    const operation = operationDraftService.operation(draft, 'id');
    expect(operation.parts.map((part) => part.amount)).toEqual([2050, 950]);
  });

  it.each([
    [['20', '20'], 'finance.error.partsTooMuch'],
    [['20', '5'], 'finance.error.partsTooLittle'],
    [['30', ''], 'finance.error.partsFull'],
    [['30', 'x'], 'finance.error.partAmount'],
    [['', ''], 'finance.error.partAmount'],
  ])('refuses items %o', (amounts, error) => {
    expect(operationDraftService.errors(withParts(...amounts)).parts).toBe(error);
  });

  it('refuses an expense without an amount and a title', () => {
    const errors = operationDraftService.errors({ ...expense, amount: '0', title: ' ' });

    expect(errors).toEqual({ amount: 'finance.error.amount', title: 'finance.error.title' });
  });

  it('refuses a transfer to the same account and allows one without a title', () => {
    const transfer = { ...operationDraftService.empty('TRANSFER'), amount: '10' };

    expect(operationDraftService.errors({ ...transfer, toId: 'bank' })).toEqual({
      to: 'finance.error.sameAccount',
    });
    expect(operationDraftService.errors({ ...transfer, toId: 'cash' })).toEqual({});
  });
});
