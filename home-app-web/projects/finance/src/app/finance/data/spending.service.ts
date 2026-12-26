import { Injectable } from '@angular/core';
import { ExpensePart, Operation } from './finance-models';

@Injectable({ providedIn: 'root' })
export class SpendingService {
  isSpending(operation: Operation): boolean {
    const { type } = operation;
    return type === 'EXPENSE' || type === 'REFUND' || this.isBoughtForMe(operation);
  }

  isBoughtForMe({ type, toId, parts }: Operation): boolean {
    return type === 'BORROWED' && !toId && parts.length > 0;
  }

  amountOf(operation: Operation): number {
    return this.sumOf(this.partsOf(operation));
  }

  partsOf(operation: Operation): readonly ExpensePart[] {
    if (operation.type !== 'REFUND') {
      return operation.parts;
    }
    return operation.parts.map((part) => ({ ...part, amount: -part.amount }));
  }

  private sumOf(parts: readonly ExpensePart[]): number {
    return parts.reduce((sum, part) => sum + part.amount, 0);
  }
}
