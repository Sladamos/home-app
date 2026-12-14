import { signal } from '@angular/core';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE, ClockService } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { provideHttpClient } from '@angular/common/http';
import { ExpenseTemplate } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { TemplateSearchService } from './template-search.service';

const KINDS = [
  { id: 'food', name: 'Jedzenie' },
  { id: 'travel', name: 'Transport' },
];

function template(title: string, kindId: string, shop = ''): ExpenseTemplate {
  return { id: title, title, shop, kindId, amount: 100, accountId: 'bank', purpose: 'MUST' };
}

describe('TemplateSearchService', () => {
  const templates = signal<readonly ExpenseTemplate[]>([]);
  let templateSearchService: TemplateSearchService;

  beforeEach(() => {
    templates.set([
      template('Bilet miesięczny', 'travel'),
      template('Duży obiad', 'food', 'Bar Żaczek'),
      template('Obiad w pracy', 'food'),
      template('Kebab', 'food'),
    ]);
    const operations = signal([
      { title: 'kebab', parts: [] },
      { title: 'Kebab', parts: [] },
      { title: '', parts: [{ name: 'Obiad w pracy' }] },
    ]);
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: ClockService, useValue: { today: () => '2026-03-01' } },
        { provide: FinancePlanService, useValue: { expenseTemplates: templates } },
        {
          provide: FinanceService,
          useValue: {
            operations,
            shops: signal([]),
            activeKinds: signal(KINDS),
            activeAccounts: signal([{ id: 'cash', name: 'Gotówka' }]),
            kindOf: (id: string) => KINDS.find((kind) => kind.id === id),
          },
        },
      ],
    });
    templateSearchService = TestBed.inject(TemplateSearchService);
  });

  function found(text: string): readonly string[] {
    return templateSearchService.matching(text).map(({ title }) => title);
  }

  it('puts the most used templates first', () => {
    expect(templateSearchService.mostUsed().map(({ title }) => title)).toEqual([
      'Kebab',
      'Obiad w pracy',
      'Bilet miesięczny',
      'Duży obiad',
    ]);
  });

  it('finds a template by the beginning of any word, without Polish letters', () => {
    expect(found('mies')).toEqual(['Bilet miesięczny']);
    expect(found('zacz')).toEqual(['Duży obiad']);
    expect(found('ob')).toEqual(['Obiad w pracy', 'Duży obiad']);
  });

  it('finds templates by their kind', () => {
    expect(found('jedzenie')).toEqual(['Kebab', 'Obiad w pracy', 'Duży obiad']);
  });

  it('ignores the amount, the day, the account and the purpose', () => {
    expect(found('kebab 35 zł wczoraj gotówką chcę')).toEqual(['Kebab']);
    expect(found('35 wczoraj')).toEqual([]);
  });

  it('suggests nothing when a word does not fit', () => {
    expect(found('kebab z Olą')).toEqual([]);
    expect(found('')).toEqual([]);
  });

  it('suggests at most five templates', () => {
    templates.set(Array.from({ length: 30 }, (_, index) => template(`Obiad ${index}`, 'food')));

    expect(found('obiad')).toHaveLength(5);
  });
});
