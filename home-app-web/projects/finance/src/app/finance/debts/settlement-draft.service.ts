import { Injectable, inject } from '@angular/core';
import { Operation, OperationType } from '../data/finance-models';
import {
  DraftErrors,
  OperationDraft,
  OperationDraftService,
} from '../dialog/operation-draft.service';
import { MoneyService } from '../shared/money.service';
import { Debt } from './debt.service';

@Injectable({ providedIn: 'root' })
export class SettlementDraftService {
  private readonly operationDraftService = inject(OperationDraftService);
  private readonly moneyService = inject(MoneyService);

  typesOf(loan: Operation): readonly OperationType[] {
    return [loan.type === 'LENT' ? 'RETURNED' : 'PAID_BACK', 'EXPENSE'];
  }

  empty(debt: Debt): OperationDraft {
    const { loan } = debt;
    const [withMoney] = this.typesOf(loan);
    const start = this.operationDraftService.empty(withMoney);
    const accountId = this.accountIdOf(loan) || start.fromId || start.toId;
    return {
      ...start,
      amount: this.moneyService.fieldText(debt.left),
      title: loan.title,
      fromId: accountId,
      toId: accountId,
    };
  }

  of(loan: Operation, settlement: Operation): OperationDraft {
    const accountId = this.accountIdOf(loan);
    const draft = this.operationDraftService.of(settlement);
    return { ...draft, fromId: draft.fromId || accountId, toId: draft.toId || accountId };
  }

  isConversion(debt: Debt, draft: OperationDraft): boolean {
    return debt.loan.type === 'LENT' && draft.type === 'EXPENSE';
  }

  errors(debt: Debt, draft: OperationDraft): DraftErrors {
    const settlement = this.prepared(debt, draft);
    const errors = this.operationDraftService.errors(settlement);
    const total = this.operationDraftService.totalOf(settlement);
    const split = this.operationDraftService.isSplit(settlement);
    const limitError = this.limitError(debt, draft, total);
    return this.operationDraftService.withoutEmpty({
      ...errors,
      amount: errors.amount ?? (split ? undefined : limitError),
      parts: errors.parts ?? (split ? limitError : undefined),
      date: settlement.date < debt.loan.date ? 'finance.error.beforeLoan' : undefined,
    });
  }

  operation(debt: Debt, draft: OperationDraft, id: string): Operation {
    const settlement = this.prepared(debt, draft);
    const expense = draft.type === 'EXPENSE';
    return {
      ...this.operationDraftService.operation(settlement, id),
      title: expense ? settlement.title.trim() : '',
      debtId: debt.loan.id,
    };
  }

  private prepared(debt: Debt, draft: OperationDraft): OperationDraft {
    if (!this.isConversion(debt, draft)) {
      return draft;
    }
    const { loan, left } = debt;
    const amount = this.moneyService.fieldText(left);
    return { ...draft, amount, date: loan.date, fromId: this.accountIdOf(loan) };
  }

  private limitError(debt: Debt, draft: OperationDraft, total: number): string | undefined {
    if (!this.isConversion(debt, draft)) {
      return total > debt.left ? 'finance.error.debtLeft' : undefined;
    }
    if (total === debt.left) {
      return undefined;
    }
    return total > debt.left ? 'finance.error.partsTooMuch' : 'finance.error.partsTooLittle';
  }

  private accountIdOf(loan: Operation): string {
    return loan.fromId ?? loan.toId ?? '';
  }
}
