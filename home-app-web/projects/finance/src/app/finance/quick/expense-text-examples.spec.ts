import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE, ClockService } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { FinanceService } from '../data/finance.service';
import { ExpenseTextService, UnderstoodExpense } from './expense-text.service';

type Example = readonly [string, Partial<UnderstoodExpense>];

const EXAMPLES: readonly Example[] = [
  ['kebab 32 chcę', { title: 'Kebab', amount: '32', kindId: 'Jedzenie', purpose: 'WANT' }],
  ['kebab 32 muszę', { title: 'Kebab', amount: '32', kindId: 'Jedzenie', purpose: 'MUST' }],
  ['kebab 32', { title: 'Kebab', amount: '32', kindId: 'Jedzenie', purpose: 'WANT' }],
  [
    'muszę kupić chleb 5 zł',
    { title: 'Kupić chleb', amount: '5', kindId: 'Jedzenie', purpose: 'MUST' },
  ],
  [
    'chcę kupić lego 200',
    { title: 'Kupić lego', amount: '200', kindId: 'Dla mnie', purpose: 'WANT' },
  ],
  [
    'musiałem zapłacić za dentystę 250',
    { title: 'Zapłacić za dentystę', amount: '250', kindId: 'Usługi', purpose: 'MUST' },
  ],
  [
    'chciałam nową sukienkę 180',
    { title: 'Nową sukienkę', amount: '180', kindId: 'Ubiór', purpose: 'WANT' },
  ],
  [
    'musiałam taxi 28 wczoraj',
    { title: 'Taxi', amount: '28', kindId: 'Transport', purpose: 'MUST', date: '2026-12-13' },
  ],
  [
    'chciałem piwo 12 gotówką',
    { title: 'Piwo', amount: '12', kindId: 'Dla mnie', purpose: 'WANT', fromId: 'Gotówka' },
  ],
  ['MUSZĘ LEKI 45', { title: 'Leki', amount: '45', kindId: 'Zdrowie', purpose: 'MUST' }],
  ['musze leki 45', { title: 'Leki', amount: '45', kindId: 'Zdrowie', purpose: 'MUST' }],
  ['chce lody 12', { title: 'Lody', amount: '12', kindId: 'Jedzenie', purpose: 'WANT' }],
  ['chcem lody 12', { title: 'Lody', amount: '12', kindId: 'Jedzenie', purpose: 'WANT' }],
  [
    'nie muszę ale chcę kino 35',
    { title: 'Kino', amount: '35', kindId: 'Dla mnie', purpose: 'WANT' },
  ],
  [
    'nie chcę, ale muszę buty 100',
    { title: 'Buty', amount: '100', kindId: 'Ubiór', purpose: 'MUST' },
  ],
  ['nie musiałem, gra 99', { title: 'Gra', amount: '99', kindId: 'Dla mnie', purpose: 'WANT' }],
  ['chciałbym kawę 16', { title: 'Kawę', amount: '16', kindId: 'Jedzenie', purpose: 'WANT' }],
  [
    'prezent dla mamy 150',
    { title: 'Prezent dla mamy', amount: '150', kindId: 'Prezenty', purpose: 'WANT' },
  ],
  [
    'prezent dla mamy 150 prezenty muszę',
    { title: 'Prezent dla mamy', amount: '150', kindId: 'Prezenty', purpose: 'MUST' },
  ],
  [
    'orlen hot dog 12',
    { title: 'Hot dog', shop: 'Orlen', amount: '12', kindId: 'Jedzenie', purpose: 'MUST' },
  ],
  ['paliwo 12', { title: 'Paliwo', amount: '12', kindId: 'Transport', purpose: 'MUST' }],
  ['musztarda 6', { title: 'Musztarda', amount: '6', kindId: 'Jedzenie', purpose: 'MUST' }],
  ['chleb i leki 60', { title: 'Chleb i leki', amount: '60' }],
];

describe('ExpenseTextService on everyday sentences', () => {
  let expenseTextService: ExpenseTextService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: ClockService, useValue: { today: () => '2026-12-14' } },
      ],
    });
    expenseTextService = TestBed.inject(ExpenseTextService);
    TestBed.inject(FinanceService).load();
    const backend = TestBed.inject(HttpTestingController);
    backend.expectOne('/api/finance/accounts').flush([
      { id: 'Konto', name: 'Konto', icon: 'bank', type: 'CURRENT', archived: false },
      { id: 'Gotówka', name: 'Gotówka', icon: 'wallet', type: 'CASH', archived: false },
    ]);
    backend
      .expectOne('/api/finance/kinds')
      .flush([
        kind('Jedzenie', 'food', 'MUST'),
        kind('Dla mnie', 'star', 'WANT'),
        kind('Ubiór', 'shirt', 'MUST'),
        kind('Usługi', 'wrench', 'MUST'),
        kind('Prezenty', 'gift', 'WANT'),
        kind('Zdrowie', 'health', 'MUST'),
        kind('Transport', 'bus', 'MUST'),
      ]);
    backend.expectOne('/api/finance/operations').flush([kebab(), fuel()]);
    backend.expectOne('/api/finance/highlighted-kinds').flush({ mode: 'BIGGEST', kindIds: [] });
    backend.expectOne('/api/finance/assignments').flush([]);
    backend.expectOne('/api/finance/limits').flush({ want: null, kinds: [] });
    backend.expectOne('/api/finance/recurring-expenses').flush([]);
    backend.expectOne('/api/finance/recurring-incomes').flush([]);
    backend.expectOne('/api/finance/goals').flush([]);
    backend.expectOne('/api/finance/expense-templates').flush([]);
  });

  function kind(name: string, icon: string, purpose: string) {
    return { id: name, name, icon, purpose, archived: false };
  }

  function kebab() {
    return expense('1', 'Kebab', '', { kindId: 'Jedzenie', purpose: 'WANT' });
  }

  function fuel() {
    return expense('2', 'Paliwo', 'Orlen', { kindId: 'Transport', purpose: 'MUST' });
  }

  function expense(id: string, title: string, shop: string, choice: object) {
    const parts = [{ ...choice, name: '', amount: 100 }];
    const flow = { type: 'EXPENSE', amount: 100, fromAccountId: 'Konto', shop, markers: [], parts };
    return { id, date: '2026-12-01', title, description: '', flow };
  }

  it.each(EXAMPLES)('understands "%s"', (text, expected) => {
    expect(expenseTextService.understand(text)).toEqual({
      amount: '',
      date: '2026-12-14',
      title: '',
      shop: '',
      fromId: 'Konto',
      kindId: '',
      purpose: '',
      ...expected,
    });
  });
});
