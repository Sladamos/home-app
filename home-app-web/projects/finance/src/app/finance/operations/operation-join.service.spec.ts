import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { translationTesting } from '../../../testing/translation-testing';
import { OperationJoinService } from './operation-join.service';

function operation(id: string, change: Partial<Operation> = {}): Operation {
  return {
    id,
    type: 'EXPENSE',
    date: '2026-12-14',
    title: 'Transport',
    description: '',
    amount: 1000,
    fromId: 'cash',
    toId: null,
    purpose: 'UNKNOWN',
    source: 'OTHER',
    shop: '',
    markers: [],
    parts: [{ kindId: 'bus', name: '', purpose: 'MUST', amount: 1000 }],
    person: '',
    dueDate: '',
    debtId: null,
    expenseId: null,
    ...change,
  };
}

describe('OperationJoinService', () => {
  const operations = signal<readonly Operation[]>([]);
  let service: OperationJoinService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [{ provide: FinanceService, useValue: { operations } }],
    });
    service = TestBed.inject(OperationJoinService);
    operations.set([]);
  });

  it('joins expenses of one day and one account', () => {
    expect(service.canJoin(operation('first'), operation('second'))).toBe(true);
  });

  it('never joins other days, other accounts or the same row', () => {
    const first = operation('first');
    expect(service.canJoin(first, first)).toBe(false);
    expect(service.canJoin(first, operation('later', { date: '2026-12-15' }))).toBe(false);
    expect(service.canJoin(first, operation('bank', { fromId: 'bank' }))).toBe(false);
  });

  it('moves only ordinary expenses without returned goods', () => {
    const returned = operation('returned');
    operations.set([returned, operation('refund', { type: 'REFUND', expenseId: 'returned' })]);

    expect(service.canMove(returned)).toBe(false);
    expect(service.canMove(operation('loan', { debtId: 'debt' }))).toBe(false);
    expect(service.canMove(operation('salary', { type: 'INCOME' }))).toBe(false);
    expect(service.canJoin(operation('first'), returned)).toBe(true);
    expect(service.canJoin(operation('first'), operation('income', { type: 'INCOME' }))).toBe(
      false,
    );
  });
});
