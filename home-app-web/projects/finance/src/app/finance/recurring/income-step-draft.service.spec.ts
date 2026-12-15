import { TestBed } from '@angular/core/testing';
import { describe, expect, it } from 'vitest';
import { Account } from '../data/finance-models';
import { translationTesting } from '../../../testing/translation-testing';
import { FinanceService } from '../data/finance.service';
import { IncomeStepDraft, IncomeStepDraftService } from './income-step-draft.service';

const SALARY_ACCOUNT: Account = {
  id: 'bank',
  name: 'Konto',
  icon: 'bank',
  type: 'CURRENT',
  archived: false,
};
const SAVINGS: Account = { ...SALARY_ACCOUNT, id: 'flat', name: 'Mieszkanie', type: 'SAVINGS' };

function serviceWith(accounts: readonly Account[]): IncomeStepDraftService {
  TestBed.configureTestingModule({
    imports: [translationTesting],
    providers: [
      {
        provide: FinanceService,
        useValue: {
          accountOf: (id: string | null) => accounts.find((account) => account.id === id),
          isEveryday: (account: Account) => account.type === 'CURRENT' || account.type === 'CASH',
        },
      },
    ],
  });
  return TestBed.inject(IncomeStepDraftService);
}

function draft(change: Partial<IncomeStepDraft>): IncomeStepDraft {
  return { id: '1', type: 'TRANSFER', amount: '2000', accountId: 'flat', purpose: '', ...change };
}

describe('IncomeStepDraftService', () => {
  it('turns planned steps into fields and back', () => {
    const service = serviceWith([SALARY_ACCOUNT, SAVINGS]);
    const drafts = service.draftsOf([
      { type: 'TRANSFER', amount: 200_000, accountId: 'flat' },
      { type: 'ASSIGNMENT', amount: 100_050, purpose: 'WANT' },
    ]);

    expect(service.stepsOf(drafts)).toEqual([
      { type: 'TRANSFER', amount: 200_000, accountId: 'flat' },
      { type: 'ASSIGNMENT', amount: 100_050, purpose: 'WANT' },
    ]);
  });

  it('accepts a full transfer and a full assignment', () => {
    const service = serviceWith([SALARY_ACCOUNT, SAVINGS]);

    expect(service.problemOf(draft({}), 'bank')).toBeUndefined();
    expect(
      service.problemOf(draft({ type: 'ASSIGNMENT', accountId: '', purpose: 'MUST' }), 'bank'),
    ).toBeUndefined();
    expect(service.allValid([], 'bank', 0)).toBe(true);
    expect(service.allValid([draft({})], 'bank', 200_000)).toBe(true);
  });

  it('points at what is missing in a step', () => {
    const service = serviceWith([SALARY_ACCOUNT, SAVINGS]);

    expect(service.problemOf(draft({ amount: '' }), 'bank')).toBe('amount');
    expect(service.problemOf(draft({ amount: '0' }), 'bank')).toBe('amount');
    expect(service.problemOf(draft({ accountId: '' }), 'bank')).toBe('account');
    expect(service.problemOf(draft({ accountId: 'bank' }), 'bank')).toBe('account');
    expect(service.problemOf(draft({ type: 'ASSIGNMENT', purpose: '' }), 'bank')).toBe('purpose');
    expect(service.allValid([draft({}), draft({ amount: '' })], 'bank', 900_000)).toBe(false);
  });

  it('assigns only money that comes into an everyday account', () => {
    const service = serviceWith([SALARY_ACCOUNT, SAVINGS]);
    const assignment = draft({ type: 'ASSIGNMENT', purpose: 'WANT' });

    expect(service.problemOf(assignment, 'flat')).toBe('notEveryday');
    expect(service.problemOf(draft({ accountId: 'bank' }), 'flat')).toBeUndefined();
  });

  it('never lets the steps go above the income', () => {
    const service = serviceWith([SALARY_ACCOUNT, SAVINGS]);
    const steps = [
      draft({ amount: '2000' }),
      draft({ type: 'ASSIGNMENT', purpose: 'WANT', amount: '1000,01' }),
    ];

    expect(service.totalOf(steps)).toBe(300_001);
    expect(service.fitsIn(steps, 300_001)).toBe(true);
    expect(service.fitsIn(steps, 300_000)).toBe(false);
    expect(service.allValid(steps, 'bank', 300_000)).toBe(false);
  });
});
