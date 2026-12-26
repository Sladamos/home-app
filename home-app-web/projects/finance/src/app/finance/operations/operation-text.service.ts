import { Injectable, inject } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { FinanceService } from '../data/finance.service';
import { SpendingService } from '../data/spending.service';
import { LoanType, Operation, OperationType } from '../data/finance-models';
import { DebtService } from '../debts/debt.service';

const SIGNS: Readonly<Record<OperationType, string>> = {
  EXPENSE: '−',
  INCOME: '+',
  TRANSFER: '',
  LENT: '−',
  BORROWED: '+',
  RETURNED: '+',
  PAID_BACK: '−',
  REFUND: '+',
};

@Injectable({ providedIn: 'root' })
export class OperationTextService {
  private readonly financeService = inject(FinanceService);
  private readonly debtService = inject(DebtService);
  private readonly spendingService = inject(SpendingService);
  private readonly translocoService = inject(TranslocoService);

  signOf(operation: Operation): string {
    return this.spendingService.isBoughtForMe(operation) ? SIGNS.EXPENSE : SIGNS[operation.type];
  }

  titleOf(operation: Operation): string {
    if (this.loanTypeOf(operation)) {
      return this.loanOf(operation)?.person ?? '';
    }
    const bought = this.financeService.operationOf(operation.expenseId ?? '');
    const title = operation.title || bought?.title;
    return title || this.kindsOf(operation) || this.accountsOf(operation);
  }

  detailsOf(operation: Operation): string {
    return this.detailPartsOf(operation).filter(Boolean).join(' · ');
  }

  loanTypeOf(operation: Operation): LoanType | null {
    switch (operation.type) {
      case 'LENT':
      case 'RETURNED':
        return 'LENT';
      case 'BORROWED':
      case 'PAID_BACK':
        return 'BORROWED';
      default:
        return null;
    }
  }

  iconOf(operation: Operation): string {
    if (operation.type === 'INCOME') {
      return 'cash';
    }
    if (operation.type === 'TRANSFER') {
      return 'swap';
    }
    const kinds = new Set(operation.parts.map((part) => part.kindId));
    const kind = this.financeService.kindOf(operation.parts[0]?.kindId ?? '');
    return kinds.size === 1 && kind ? kind.icon : 'bag';
  }

  private loanOf(operation: Operation): Operation | undefined {
    return this.debtService.isLoan(operation.type)
      ? operation
      : this.debtService.debtOf(operation.debtId)?.loan;
  }

  private detailPartsOf(operation: Operation): readonly string[] {
    const accounts = this.accountsOf(operation);
    if (this.loanTypeOf(operation)) {
      return [
        this.loanOf(operation)?.title ?? '',
        operation.shop,
        accounts || this.kindsOf(operation),
      ];
    }
    const transferWithoutTitle = operation.type === 'TRANSFER' && !operation.title;
    return [
      operation.shop,
      this.titleOf(operation) === this.kindsOf(operation) ? '' : this.kindsOf(operation),
      transferWithoutTitle ? '' : accounts,
      this.settledDebtText(operation),
    ];
  }

  private settledDebtText(operation: Operation): string {
    const loan = this.loanOf(operation);
    return loan
      ? this.translocoService.translate(`finance.debt.expense.${loan.type}`, {
          person: loan.person,
        })
      : '';
  }

  private accountsOf(operation: Operation): string {
    const names = [operation.fromId, operation.toId]
      .map((id) => this.financeService.accountOf(id)?.name)
      .filter(Boolean);
    return names.join(' → ');
  }

  private kindsOf(operation: Operation): string {
    const names = operation.parts.map((part) => this.financeService.kindOf(part.kindId)?.name);
    return [...new Set(names)].filter(Boolean).join(', ');
  }
}
