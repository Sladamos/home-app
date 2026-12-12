import { Injectable, computed, inject } from '@angular/core';
import { ClockService } from '@home-app/shell';
import { DebtRole, LOAN_TYPES, LoanType, Operation, OperationType } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';

export interface Debt {
  readonly loan: Operation;
  readonly settlements: readonly Operation[];
  readonly settled: number;
  readonly left: number;
  readonly late: boolean;
  readonly converted: boolean;
}

@Injectable({ providedIn: 'root' })
export class DebtService {
  private readonly financeService = inject(FinanceService);
  private readonly clockService = inject(ClockService);

  readonly debts = computed<readonly Debt[]>(() => {
    const operations = this.financeService.operations();
    return operations
      .filter((operation) => this.isLoan(operation.type))
      .map((loan) =>
        this.debtMadeOf(
          loan,
          operations.filter((operation) => operation.debtId === loan.id),
        ),
      );
  });
  readonly open = computed(() => this.debts().filter((debt) => debt.left > 0));
  readonly closed = computed(() => this.debts().filter((debt) => debt.left <= 0));
  readonly people = computed(() => {
    const names = this.debts().map(({ loan }) => loan.person);
    return [...new Set(names)].sort((first, second) => first.localeCompare(second));
  });

  isLoan(type: OperationType): type is LoanType {
    return LOAN_TYPES.some((loanType) => loanType === type);
  }

  roleOf(operation: Operation): DebtRole | null {
    const loan = this.debtOf(operation.debtId)?.loan;
    if (loan) {
      return loan.type === 'LENT' ? 'RETURNED' : 'PAID_BACK';
    }
    return this.isLoan(operation.type) ? operation.type : null;
  }

  openOf(type: LoanType): readonly Debt[] {
    return this.open().filter(({ loan }) => loan.type === type);
  }

  debtOf(loanId: string | null): Debt | undefined {
    return this.debts().find(({ loan }) => loan.id === loanId);
  }

  withoutSettlement(loanId: string, settlementId: string | null): Debt | undefined {
    const debt = this.debtOf(loanId);
    return (
      debt &&
      this.debtMadeOf(
        debt.loan,
        debt.settlements.filter((settlement) => settlement.id !== settlementId),
      )
    );
  }

  private debtMadeOf(loan: Operation, settlements: readonly Operation[]): Debt {
    const settled = settlements.reduce((sum, settlement) => sum + settlement.amount, 0);
    const left = loan.amount - settled;
    return {
      loan,
      settlements,
      settled,
      left,
      late: left > 0 && loan.dueDate !== '' && loan.dueDate < this.clockService.today(),
      converted:
        loan.type === 'LENT' && settlements.some((settlement) => settlement.type === 'EXPENSE'),
    };
  }
}
