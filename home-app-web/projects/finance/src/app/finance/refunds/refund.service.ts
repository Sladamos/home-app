import { Injectable, inject } from '@angular/core';
import { ExpensePart, Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';

export interface RefundableItem {
  readonly key: string;
  readonly part: ExpensePart;
  readonly left: number;
}

@Injectable({ providedIn: 'root' })
export class RefundService {
  private readonly financeService = inject(FinanceService);

  refundsOf(expenseId: string): readonly Operation[] {
    return this.financeService
      .operations()
      .filter((operation) => operation.expenseId === expenseId)
      .sort((first, second) => first.date.localeCompare(second.date));
  }

  refundableItems(expense: Operation, editedRefundId: string | null): readonly RefundableItem[] {
    if (expense.type !== 'EXPENSE' || expense.debtId) {
      return [];
    }
    const refundedParts = this.refundsOf(expense.id)
      .filter((refund) => refund.id !== editedRefundId)
      .flatMap((refund) => refund.parts);
    const parts = new Map(expense.parts.map((part) => [this.keyOf(part), part]));
    return [...parts]
      .map(([key, part]) => ({
        key,
        part,
        left: this.amountOf(expense.parts, key) - this.amountOf(refundedParts, key),
      }))
      .filter(({ left }) => left > 0);
  }

  amountOf(parts: readonly ExpensePart[], key: string): number {
    return parts
      .filter((part) => this.keyOf(part) === key)
      .reduce((sum, part) => sum + part.amount, 0);
  }

  private keyOf({ kindId, purpose, name }: ExpensePart): string {
    return [kindId, purpose, name].join('/');
  }
}
