import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE, ClockService } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { FinanceService } from '../data/finance.service';
import { ExpenseTextService, UnderstoodExpense } from './expense-text.service';

const NOTHING: UnderstoodExpense = {
  amount: '',
  date: '2026-03-01',
  title: '',
  shop: '',
  fromId: 'bank',
  kindId: '',
  purpose: '',
};

describe('ExpenseTextService', () => {
  let expenseTextService: ExpenseTextService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: ClockService, useValue: { today: () => '2026-03-01' } },
      ],
    });
    expenseTextService = TestBed.inject(ExpenseTextService);
    TestBed.inject(FinanceService).load();
    const backend = TestBed.inject(HttpTestingController);
    backend.expectOne('/api/finance/accounts').flush([
      { id: 'cash', name: 'Gotówka', icon: 'wallet', type: 'CASH', archived: false },
      { id: 'bank', name: 'Konto', icon: 'bank', type: 'CURRENT', archived: false },
      { id: 'joint', name: 'Wspólne konto', icon: 'bank', type: 'CURRENT', archived: false },
      { id: 'old', name: 'Dawne', icon: 'bank', type: 'CURRENT', archived: true },
    ]);
    backend
      .expectOne('/api/finance/kinds')
      .flush([
        kind('food', 'Jedzenie', 'MUST'),
        kind('travel', 'Transport', 'MUST'),
        kind('me', 'Dla mnie', 'WANT'),
        { ...kind('gone', 'Prasa', 'WANT'), archived: true },
      ]);
    backend
      .expectOne('/api/finance/operations')
      .flush([
        expense('1', { shop: 'Orlen', kindId: 'travel' }),
        expense('2', { shop: 'Orlen', kindId: 'travel' }),
        expense('3', { shop: 'Sklep u Basi', kindId: 'food' }),
        expense('4', { shop: 'Sklep u Basi', kindId: 'me' }),
        expense('5', { title: 'Kebab', kindId: 'food', purpose: 'WANT' }),
        expense('6', { title: 'Gazeta', kindId: 'gone' }),
        expense('7', { title: 'Zakupy', partName: 'Klocki', kindId: 'me' }),
      ]);
    backend.expectOne('/api/finance/highlighted-kinds').flush({ mode: 'BIGGEST', kindIds: [] });
    backend.expectOne('/api/finance/assignments').flush([]);
    backend.expectOne('/api/finance/limits').flush({ want: null, kinds: [] });
    backend.expectOne('/api/finance/recurring-expenses').flush([]);
    backend.expectOne('/api/finance/recurring-incomes').flush([]);
    backend.expectOne('/api/finance/goals').flush([]);
    backend.expectOne('/api/finance/expense-templates').flush([]);
  });

  function kind(id: string, name: string, purpose: string) {
    return { id, name, icon: 'bag', purpose, archived: false };
  }

  function expense(
    id: string,
    {
      title = '',
      shop = '',
      partName = '',
      kindId,
      purpose = 'MUST',
    }: { title?: string; shop?: string; partName?: string; kindId: string; purpose?: string },
  ) {
    const parts = [{ kindId, name: partName, purpose, amount: 100 }];
    const flow = { type: 'EXPENSE', amount: 100, fromAccountId: 'bank', shop, markers: [], parts };
    return { id, date: `2026-02-0${id}`, title, description: '', flow };
  }

  function expectUnderstood(text: string, expected: Partial<UnderstoodExpense>): void {
    expect(expenseTextService.understand(text)).toEqual({ ...NOTHING, ...expected });
  }

  it('understands the shop, the amount and the kind in any order', () => {
    const expected = { shop: 'Lidl', amount: '80', kindId: 'food', purpose: 'MUST' } as const;

    expectUnderstood('lidl 80 jedzenie', expected);
    expectUnderstood('Jedzenie, 80 zł, Lidl.', expected);
    expectUnderstood('80zł w Lidlu na jedzenie', expected);
  });

  it('keeps the words it does not know as the title', () => {
    expectUnderstood('Prezent dla Oli 50', { title: 'Prezent dla Oli', amount: '50' });
    expectUnderstood('  ', {});
  });

  it('starts the title with a capital letter and keeps deliberate capitals', () => {
    expectUnderstood('żarówki 25', { title: 'Żarówki', amount: '25' });
    expectUnderstood('iPhone 3000', { title: 'iPhone', amount: '3000' });
    expectUnderstood('TV 1200', { title: 'TV', amount: '1200' });
    expectUnderstood('ŻARÓWKI DO LAMPY 25', { title: 'Żarówki do lampy', amount: '25' });
  });

  it('reads amounts with grosze', () => {
    expectUnderstood('12,50', { amount: '12,50' });
    expectUnderstood('12.5 zł', { amount: '12.5' });
    expectUnderstood('12 zł 50 gr', { amount: '12,50' });
    expectUnderstood('12 złotych 5 groszy', { amount: '12,05' });
  });

  it('adds up amounts joined with a plus', () => {
    expectUnderstood('zakupki 7+8+12.50+3,20', { title: 'Zakupki', amount: '30,70' });
    expectUnderstood('zakupki za 7 + 8 zł', { title: 'Zakupki', amount: '15' });
    expectUnderstood('zakupki 7zł + 8,50 zł', { title: 'Zakupki', amount: '15,50' });
    expectUnderstood('zakupki 7+8 12 lutego', {
      title: 'Zakupki',
      amount: '15',
      date: '2026-02-12',
    });
  });

  it('keeps a sum in the title when another number has the currency', () => {
    expectUnderstood('promocja 1+1 gratis 20 zł', { title: 'Promocja 1+1 gratis', amount: '20' });
  });

  it('does not guess between a sum and another number', () => {
    expectUnderstood('piwo 2 7+8', { title: 'Piwo 2 7+8' });
    expectUnderstood('zakupki 7+', { title: 'Zakupki 7+' });
  });

  it('prefers the number with the currency over other numbers', () => {
    expectUnderstood('2 piwa 14 zł', { title: '2 piwa', amount: '14' });
    expectUnderstood('szynka 200 gr 15 zł', { title: 'Szynka 200 gr', amount: '15' });
  });

  it('does not guess the amount when there is more than one candidate', () => {
    expectUnderstood('piwo 2 14', { title: 'Piwo 2 14' });
    expectUnderstood('telefon 1 200 zł', { title: 'Telefon 1 200 zł' });
    expectUnderstood('chleb 5 zł mleko 4 zł', { title: 'Chleb 5 zł mleko 4 zł' });
    expectUnderstood('guma 50 gr', { title: 'Guma 50 gr' });
  });

  it('recognises the day, also across the end of a month', () => {
    expectUnderstood('wczoraj 20', { amount: '20', date: '2026-02-28' });
    expectUnderstood('Przedwczoraj 20', { amount: '20', date: '2026-02-27' });
    expectUnderstood('dziś 20', { amount: '20' });
    expectUnderstood('yesterday 20', { amount: '20', date: '2026-02-28' });
  });

  it('takes a day without a year in the nearest year, also tomorrow', () => {
    expectUnderstood('kino 35 2.03', { title: 'Kino', amount: '35', date: '2026-03-02' });
    expectUnderstood('kino 35 2 marca', { title: 'Kino', amount: '35', date: '2026-03-02' });
    expectUnderstood('kino 35 20.08', { title: 'Kino', amount: '35', date: '2026-08-20' });
    expectUnderstood('kino 35 20.09', { title: 'Kino', amount: '35', date: '2025-09-20' });
  });

  it('reads a written date and takes a day without a year in the nearest year', () => {
    expectUnderstood('lidl 80 12 lutego', { shop: 'Lidl', amount: '80', date: '2026-02-12' });
    expectUnderstood('14.02 kino 35', { title: 'Kino', amount: '35', date: '2026-02-14' });
    expectUnderstood('kino 35 1.03', { title: 'Kino', amount: '35', date: '2026-03-01' });
    expectUnderstood('5 grudnia prezent 200', {
      title: 'Prezent',
      amount: '200',
      date: '2025-12-05',
    });
    expectUnderstood('prezent 200 24.12.2024', {
      title: 'Prezent',
      amount: '200',
      date: '2024-12-24',
    });
    expectUnderstood('prezent 200 24 grudnia 2024', {
      title: 'Prezent',
      amount: '200',
      date: '2024-12-24',
    });
    expectUnderstood('prezent 200 24.12.24', {
      title: 'Prezent',
      amount: '200',
      date: '2024-12-24',
    });
  });

  it('reads a day of the week and days ago', () => {
    expectUnderstood('kino 35 w piątek', { title: 'Kino', amount: '35', date: '2026-02-27' });
    expectUnderstood('w zeszłą niedzielę kino 35', {
      title: 'Kino',
      amount: '35',
      date: '2026-02-22',
    });
    expectUnderstood('kino 35 we wtorek', { title: 'Kino', amount: '35', date: '2026-02-24' });
    expectUnderstood('kino 35 3 dni temu', { title: 'Kino', amount: '35', date: '2026-02-26' });
  });

  it('keeps an amount with grosze and a day that does not exist out of the date', () => {
    expectUnderstood('chleb 12.50', { title: 'Chleb', amount: '12.50' });
    expectUnderstood('chleb 5.10', { title: 'Chleb', amount: '5.10' });
    expectUnderstood('chleb 31 lutego', { title: 'Chleb lutego', amount: '31' });
    expectUnderstood('chleb 5 marca', { title: 'Chleb marca', amount: '5' });
  });

  it('recognises where the money came from', () => {
    expectUnderstood('20 gotówką', { amount: '20', fromId: 'cash' });
    expectUnderstood('20 z konta', { amount: '20' });
    expectUnderstood('20 w biedronce', { amount: '20', shop: 'Biedronka' });
    expectUnderstood('20 wspólne konto', { amount: '20', fromId: 'joint' });
    expectUnderstood('20 dawne', { amount: '20', title: 'Dawne' });
  });

  it('recognises a kind of several words and not an archived one', () => {
    expectUnderstood('klocki 99 dla mnie', {
      title: 'Klocki',
      amount: '99',
      kindId: 'me',
      purpose: 'WANT',
    });
    expectUnderstood('prasa 9', { title: 'Prasa', amount: '9' });
  });

  it('learns the kind from earlier expenses', () => {
    expectUnderstood('orlen 200', {
      shop: 'Orlen',
      amount: '200',
      kindId: 'travel',
      purpose: 'MUST',
    });
    expectUnderstood('KEBAB 32', { title: 'Kebab', amount: '32', kindId: 'food', purpose: 'WANT' });
    expectUnderstood('klocki 50', { title: 'Klocki', amount: '50', kindId: 'me', purpose: 'MUST' });
  });

  it('trusts the written kind more than the history', () => {
    expectUnderstood('orlen 30 jedzenie', {
      shop: 'Orlen',
      amount: '30',
      kindId: 'food',
      purpose: 'MUST',
    });
  });

  it('does not guess the kind when the history differs or the kind is archived', () => {
    expectUnderstood('sklep u basi 15', { shop: 'Sklep u Basi', amount: '15' });
    expectUnderstood('gazeta 8', { title: 'Gazeta', amount: '8' });
  });

  it('recognises whether the expense was a must or a want', () => {
    expectUnderstood('kebab 32 muszę', {
      title: 'Kebab',
      amount: '32',
      kindId: 'food',
      purpose: 'MUST',
    });
    expectUnderstood('chcę 80 jedzenie', { amount: '80', kindId: 'food', purpose: 'WANT' });
    expectUnderstood('kwiaty 40 chce', { title: 'Kwiaty', amount: '40', purpose: 'WANT' });
    expectUnderstood('chleb 5 musiałam', { title: 'Chleb', amount: '5', purpose: 'MUST' });
  });

  it('does not choose between a must and a want written together', () => {
    expectUnderstood('kwiaty 40 muszę chcę', { title: 'Kwiaty muszę chcę', amount: '40' });
  });

  it('tells what was written apart from what was guessed', () => {
    expect(expenseTextService.writtenIn('orlen 200 wczoraj gotówką chcę')).toEqual({
      amount: '200',
      date: '2026-02-28',
      fromId: 'cash',
      purpose: 'WANT',
    });
    expect(expenseTextService.writtenIn('orlen')).toEqual({});
  });

  it('keeps tomorrow at the end of a year in the same year', () => {
    expect(expenseTextService.writtenIn('słuchawki 404 29.12', '2026-12-28').date).toBe(
      '2026-12-29',
    );
    expect(expenseTextService.writtenIn('prezent 50 2.01', '2026-12-28').date).toBe('2027-01-02');
    expect(expenseTextService.writtenIn('prezent 50 30.12', '2027-01-02').date).toBe('2026-12-30');
  });

  it('does not take a longer word for a known name', () => {
    expectUnderstood('kontakt 20', { title: 'Kontakt', amount: '20' });
    expectUnderstood('transporter 20', { title: 'Transporter', amount: '20' });
  });
});
