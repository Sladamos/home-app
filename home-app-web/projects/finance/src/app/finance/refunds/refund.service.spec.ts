import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ExpensePart, Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { RefundService } from './refund.service';

const part = (name: string, amount: number): ExpensePart => ({
  kindId: 'clothes',
  name,
  purpose: 'WANT',
  amount,
});

function operation(id: string, change: Partial<Operation>): Operation {
  return {
    id,
    type: 'EXPENSE',
    date: '2026-12-05',
    title: '',
    description: '',
    amount: 0,
    fromId: 'bank',
    toId: null,
    purpose: 'UNKNOWN',
    source: 'OTHER',
    shop: '',
    markers: [],
    parts: [],
    person: '',
    dueDate: '',
    debtId: null,
    expenseId: null,
    ...change,
  };
}

describe('RefundService', () => {
  const operations = signal<readonly Operation[]>([]);
  let refundService: RefundService;
  const expense = operation('expense', {
    parts: [part('Buty', 20000), part('Buty', 20000), part('Czapka', 5000)],
  });

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [{ provide: FinanceService, useValue: { operations } }],
    });
    refundService = TestBed.inject(RefundService);
  });

  function leftItems(editedRefundId: string | null = null) {
    return refundService
      .refundableItems(expense, editedRefundId)
      .map(({ part: { name }, left }) => [name, left]);
  }

  it('lets equal products be returned together', () => {
    operations.set([expense]);

    expect(leftItems()).toEqual([
      ['Buty', 40000],
      ['Czapka', 5000],
    ]);
  });

  it('leaves what has not been returned yet, without the corrected return', () => {
    const refund = { type: 'REFUND', expenseId: 'expense' } as const;
    operations.set([
      expense,
      operation('first', { ...refund, parts: [part('Buty', 15000), part('Czapka', 5000)] }),
      operation('second', { ...refund, parts: [part('Buty', 5000)] }),
    ]);

    expect(leftItems()).toEqual([['Buty', 20000]]);
    expect(leftItems('first')).toEqual([
      ['Buty', 35000],
      ['Czapka', 5000],
    ]);
  });

  it('does not return incomes or expenses settling a debt', () => {
    const income = operation('income', { type: 'INCOME' });
    const converted = operation('converted', { debtId: 'loan', parts: [part('Buty', 100)] });

    expect(refundService.refundableItems(income, null)).toEqual([]);
    expect(refundService.refundableItems(converted, null)).toEqual([]);
  });
});
