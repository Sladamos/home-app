import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { ExpensePart, Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { PurchaseService } from './purchase.service';

const KINDS = [
  { id: 'clothes', name: 'Ubiór', icon: 'shirt', purpose: 'MUST', archived: false },
  { id: 'food', name: 'Jedzenie', icon: 'food', purpose: 'MUST', archived: false },
];

const part = (kindId: string, name: string, amount: number): ExpensePart => ({
  kindId,
  name,
  purpose: 'MUST',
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

const MALL = operation('mall', {
  title: 'Galeria',
  shop: 'Zara',
  parts: [part('clothes', 'Żółte buty', 25000), part('food', '', 3000)],
});
const RUNNING = operation('running', {
  title: 'Buty do biegania',
  date: '2025-05-02',
  shop: 'Decathlon',
  description: 'na prezent',
  parts: [part('clothes', '', 35000)],
});

describe('PurchaseService', () => {
  const operations = signal<readonly Operation[]>([]);
  let purchaseService: PurchaseService;

  beforeEach(() => {
    operations.set([MALL, RUNNING]);
    TestBed.configureTestingModule({
      providers: [
        {
          provide: FinanceService,
          useValue: { operations, kindOf: (id: string) => KINDS.find((kind) => kind.id === id) },
        },
      ],
    });
    purchaseService = TestBed.inject(PurchaseService);
  });

  const namesOf = (searched: string) => purchaseService.matching(searched).map(({ name }) => name);

  it('names every product, also one without its own name', () => {
    expect(namesOf('')).toEqual(['Żółte buty', 'Jedzenie', 'Buty do biegania']);
  });

  it.each([
    ['ZOLTE', ['Żółte buty']],
    ['  buty   zara ', ['Żółte buty']],
    ['buty', ['Żółte buty', 'Buty do biegania']],
    ['ubior', ['Żółte buty', 'Buty do biegania']],
    ['galeria', ['Żółte buty', 'Jedzenie']],
    ['prezent', ['Buty do biegania']],
    ['rower', []],
  ])('finds "%s" in the whole history', (searched, expected) => {
    expect(namesOf(searched)).toEqual(expected);
  });

  it('joins equal products of one expense and subtracts their returns', () => {
    const twice = operation('twice', {
      parts: [part('clothes', 'Buty', 10000), part('clothes', 'Buty', 10000)],
    });
    const refund = operation('refund', {
      type: 'REFUND',
      expenseId: 'twice',
      parts: [part('clothes', 'Buty', 5000)],
    });
    operations.set([refund, twice]);

    const purchases = purchaseService.matching('buty');

    expect(purchases).toHaveLength(1);
    expect(purchases[0]).toMatchObject({ paid: 20000, refunded: 5000 });
    expect(purchaseService.sumsOf(purchases).spent).toBe(15000);
  });

  it('leaves out incomes, transfers and loans', () => {
    operations.set([
      operation('income', { type: 'INCOME', title: 'Buty sprzedane' }),
      operation('loan', { type: 'LENT', title: 'Buty' }),
    ]);

    expect(namesOf('buty')).toEqual([]);
  });

  it('sums up what was found', () => {
    expect(purchaseService.sumsOf(purchaseService.matching('buty'))).toEqual({
      count: 2,
      spent: 60000,
      latest: '2026-12-05',
      cheapest: 25000,
      dearest: 35000,
    });
  });
});
