import { Injectable, inject } from '@angular/core';
import { ExpensePurpose, IncomeStep, IncomeStepType } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { MoneyService } from '../shared/money.service';

export interface IncomeStepDraft {
  readonly id: string;
  readonly type: IncomeStepType;
  readonly amount: string;
  readonly accountId: string;
  readonly purpose: ExpensePurpose | '';
}

export type IncomeStepProblem = 'amount' | 'account' | 'purpose' | 'notEveryday';

@Injectable({ providedIn: 'root' })
export class IncomeStepDraftService {
  private readonly financeService = inject(FinanceService);
  private readonly moneyService = inject(MoneyService);

  draftsOf(steps: readonly IncomeStep[]): readonly IncomeStepDraft[] {
    return steps.map((step) => ({
      id: crypto.randomUUID(),
      type: step.type,
      amount: this.moneyService.fieldText(step.amount),
      accountId: step.accountId ?? '',
      purpose: step.purpose ?? '',
    }));
  }

  emptyOf(type: IncomeStepType, transferAccountId: string): IncomeStepDraft {
    const accountId = type === 'TRANSFER' ? transferAccountId : '';
    return { id: crypto.randomUUID(), type, amount: '', accountId, purpose: '' };
  }

  stepsOf(drafts: readonly IncomeStepDraft[]): readonly IncomeStep[] {
    return drafts.map((draft) => {
      const amount = this.moneyService.centsOf(draft.amount) ?? 0;
      return draft.type === 'TRANSFER'
        ? { type: draft.type, amount, accountId: draft.accountId }
        : { type: draft.type, amount, purpose: draft.purpose as ExpensePurpose };
    });
  }

  problemOf(draft: IncomeStepDraft, incomeAccountId: string): IncomeStepProblem | undefined {
    if (!this.moneyService.centsOf(draft.amount)) {
      return 'amount';
    }
    if (draft.type === 'TRANSFER' && (!draft.accountId || draft.accountId === incomeAccountId)) {
      return 'account';
    }
    if (draft.type === 'ASSIGNMENT' && !draft.purpose) {
      return 'purpose';
    }
    const account = this.financeService.accountOf(incomeAccountId);
    if (draft.type === 'ASSIGNMENT' && account && !this.financeService.isEveryday(account)) {
      return 'notEveryday';
    }
    return undefined;
  }

  allValid(
    drafts: readonly IncomeStepDraft[],
    incomeAccountId: string,
    incomeCents: number,
  ): boolean {
    const everyStepFine = drafts.every((draft) => !this.problemOf(draft, incomeAccountId));
    return everyStepFine && this.fitsIn(drafts, incomeCents);
  }

  fitsIn(drafts: readonly IncomeStepDraft[], incomeCents: number): boolean {
    return this.totalOf(drafts) <= incomeCents;
  }

  totalOf(drafts: readonly IncomeStepDraft[]): number {
    return drafts.reduce((sum, draft) => sum + (this.moneyService.centsOf(draft.amount) ?? 0), 0);
  }
}
