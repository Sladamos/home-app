import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE, ClockService, ToastService } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { FinanceService } from '../data/finance.service';
import { PhoneExpenseService } from './phone-expense.service';

const API = '/api/finance';

describe('PhoneExpenseService', () => {
  let phoneExpenseService: PhoneExpenseService;
  let backend: HttpTestingController;
  let toastService: ToastService;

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
    phoneExpenseService = TestBed.inject(PhoneExpenseService);
    toastService = TestBed.inject(ToastService);
    backend = TestBed.inject(HttpTestingController);
    TestBed.inject(FinanceService).load();
    backend.expectOne(`${API}/accounts`).flush([
      { id: 'cash', name: 'Gotówka', icon: 'wallet', type: 'CASH', archived: false },
      { id: 'bank', name: 'Konto', icon: 'bank', type: 'CURRENT', archived: false },
    ]);
    backend
      .expectOne(`${API}/kinds`)
      .flush([{ id: 'food', name: 'Jedzenie', icon: 'food', purpose: 'MUST', archived: false }]);
    backend.expectOne(`${API}/operations`).flush([]);
    backend.expectOne(`${API}/highlighted-kinds`).flush({ mode: 'BIGGEST', kindIds: [] });
    backend.expectOne(`${API}/assignments`).flush([]);
    backend.expectOne(`${API}/limits`).flush({ kinds: [] });
    backend.expectOne(`${API}/recurring-expenses`).flush([]);
    backend.expectOne(`${API}/recurring-incomes`).flush([]);
    backend.expectOne(`${API}/goals`).flush([]);
    backend.expectOne(`${API}/expense-templates`).flush([
      {
        id: 'lunch',
        title: 'Obiad w pracy',
        shop: 'Stołówka',
        amount: 2800,
        accountId: 'bank',
        kindId: 'food',
        purpose: 'MUST',
      },
    ]);
  });

  function receive(...texts: readonly string[]): void {
    phoneExpenseService.check();
    const sent = texts.map((text) => ({ id: text, text, writtenOn: '2026-12-10' }));
    backend.expectOne(`${API}/phone-expenses`).flush(sent);
  }

  function waitingTexts(): readonly string[] {
    return phoneExpenseService.waiting().map(({ text }) => text);
  }

  function answerSavingOf(id: string): void {
    const saving = backend.expectOne(`${API}/operations/${id}`);
    const { date, title, description, flow } = saving.request.body;
    saving.flush({ id, date, title, description, flow: { markers: [], parts: [], ...flow } });
  }

  it('counts days from the day when the phone wrote the sentence', () => {
    receive('chleb 5 jedzenie', 'chleb 6 jedzenie wczoraj');

    const dates = phoneExpenseService.waiting().map(({ operation }) => operation.date);
    expect(dates).toEqual(['2026-12-10', '2026-12-09']);
  });

  it('tells what is missing and asks for the kind before the purpose', () => {
    receive('drobiazg', 'kebab 32 jedzenie gotówką');

    const [unclear, ready] = phoneExpenseService.waiting();
    expect(unclear.missing).toEqual(['amount', 'kind']);
    expect(ready.missing).toEqual([]);
    expect(ready.operation).toMatchObject({ amount: 3200, title: 'Kebab', fromId: 'cash' });
    expect(phoneExpenseService.ready()).toEqual([ready]);
  });

  it('fills in a template named in the sentence and lets the sentence win', () => {
    receive('obiad w pracy', 'obiad w pracy 31 gotówką');

    const operations = phoneExpenseService.waiting().map(({ operation }) => operation);
    expect(operations[0]).toMatchObject({ amount: 2800, shop: 'Stołówka', date: '2026-12-10' });
    expect(operations[1]).toMatchObject({ amount: 3100, shop: 'Stołówka', fromId: 'cash' });
  });

  it('saves every ready expense under the number given by the phone', () => {
    receive('chleb 5 jedzenie', 'drobiazg', 'masło 8 jedzenie');

    phoneExpenseService.approve(phoneExpenseService.ready());
    answerSavingOf('chleb 5 jedzenie');
    answerSavingOf('masło 8 jedzenie');

    expect(waitingTexts()).toEqual(['drobiazg']);
    expect(toastService.current()?.messageKey).toBe('finance.toast.saved');
  });

  it('keeps the expenses that could not be saved', () => {
    receive('chleb 5 jedzenie', 'masło 8 jedzenie');

    phoneExpenseService.approve(phoneExpenseService.ready());
    answerSavingOf('chleb 5 jedzenie');
    backend
      .expectOne(`${API}/operations/masło 8 jedzenie`)
      .flush('', { status: 500, statusText: 'Error' });

    expect(waitingTexts()).toEqual(['masło 8 jedzenie']);
  });

  it('brings a skipped expense back with undo', () => {
    receive('chleb 5', 'masło 8');

    phoneExpenseService.skip('chleb 5');
    expect(waitingTexts()).toEqual(['masło 8']);
    toastService.undo();

    expect(waitingTexts()).toEqual(['chleb 5', 'masło 8']);
    backend.verify();
  });

  it('removes a skipped expense once undo is gone', () => {
    receive('chleb 5', 'masło 8');

    phoneExpenseService.skip('chleb 5');
    toastService.dismiss();
    backend.expectOne({ method: 'DELETE', url: `${API}/phone-expenses/chleb 5` }).flush(null);

    expect(waitingTexts()).toEqual(['masło 8']);
  });

  it('shows a skipped expense again when it could not be removed', () => {
    receive('chleb 5');

    phoneExpenseService.skip('chleb 5');
    toastService.dismiss();
    backend
      .expectOne({ method: 'DELETE', url: `${API}/phone-expenses/chleb 5` })
      .flush('', { status: 500, statusText: 'Error' });

    expect(waitingTexts()).toEqual(['chleb 5']);
  });

  it('leaves out an expense approved while the list was on its way', () => {
    receive('chleb 5 jedzenie');
    phoneExpenseService.check();
    const late = backend.expectOne(`${API}/phone-expenses`);

    phoneExpenseService.approve(phoneExpenseService.ready());
    answerSavingOf('chleb 5 jedzenie');
    late.flush([{ id: 'chleb 5 jedzenie', text: 'chleb 5 jedzenie', writtenOn: '2026-12-10' }]);

    expect(phoneExpenseService.waiting()).toEqual([]);
  });

  it('keeps the list when the computer cannot read it', () => {
    receive('chleb 5');
    phoneExpenseService.check();
    backend.expectOne(`${API}/phone-expenses`).flush('', { status: 500, statusText: 'Error' });

    expect(waitingTexts()).toEqual(['chleb 5']);
  });
});
