import { Injectable, computed, inject } from '@angular/core';
import {
  Account,
  Assignment,
  EXPENSE_PURPOSES,
  ExpenseKind,
  Operation,
  Purpose,
} from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { SpendingService } from '../data/spending.service';
import { Period, PeriodService } from '../period/period.service';

export interface Pools extends Readonly<Record<Purpose, number>> {
  readonly total: number;
}

export interface AccountPools {
  readonly account: Account;
  readonly pools: Pools;
}

export interface PeriodSums {
  readonly income: number;
  readonly spent: number;
  readonly saved: number;
  readonly left: number;
}

export interface PurposeSum {
  readonly purpose: Purpose;
  readonly amount: number;
}

export type MoneyShare = Purpose | 'SAVED' | 'LENT' | 'UNSPENT';

export interface ShareSum {
  readonly purpose: MoneyShare;
  readonly amount: number;
}

export interface SpentKind {
  readonly kind: ExpenseKind;
  readonly amount: number;
}

interface PoolChange {
  readonly accountId: string | null;
  readonly purpose: Purpose;
  readonly amount: number;
}

@Injectable({ providedIn: 'root' })
export class SummaryService {
  private readonly financeService = inject(FinanceService);
  private readonly periodService = inject(PeriodService);
  private readonly spendingService = inject(SpendingService);

  readonly sums = computed(() => this.sumsIn(this.periodService.current()));
  readonly previousSums = computed(() => {
    const previous = this.periodService.before(this.periodService.current());
    return this.operationsIn(previous).length > 0 ? this.sumsIn(previous) : null;
  });

  private readonly operations = computed(() => this.operationsIn(this.periodService.current()));
  private readonly changes = computed(() => this.changesIn(this.periodService.current()));
  readonly pools = computed(() => this.poolsOf(this.changes()));
  readonly accountPools = computed<AccountPools[]>(() =>
    this.financeService
      .accounts()
      .filter((account) => this.financeService.isEveryday(account))
      .map((account) => ({
        account,
        changes: this.changes().filter((change) => change.accountId === account.id),
      }))
      .filter(({ account, changes }) => !account.archived || changes.length > 0)
      .map(({ account, changes }) => ({ account, pools: this.poolsOf(changes) })),
  );
  readonly incomeByPurpose = computed<ShareSum[]>(() => {
    const received = (purpose: Purpose) =>
      this.sumOf(
        this.operations().filter(
          (operation) => operation.type === 'INCOME' && operation.purpose === purpose,
        ),
      );
    const assignments = this.financeService
      .assignments()
      .filter((assignment) => this.periodService.contains(assignment.date));
    const saved = this.saved();
    const lent = this.lent();
    let unknown = received('UNKNOWN') + Math.max(0, -saved) + Math.max(0, -lent);
    const take = (wanted: number) => {
      const taken = Math.max(0, Math.min(unknown, wanted));
      unknown -= taken;
      return taken;
    };
    const assigned = EXPENSE_PURPOSES.map((purpose) => {
      const wanted = this.sumOf(assignments.filter((assignment) => assignment.purpose === purpose));
      return { purpose, amount: received(purpose) + take(wanted) };
    });
    const putAside: ShareSum[] = [
      { purpose: 'SAVED', amount: take(saved) },
      { purpose: 'LENT', amount: take(lent) },
    ];
    return [...assigned, ...putAside, { purpose: 'UNKNOWN', amount: unknown }];
  });
  readonly outgoingByPurpose = computed<ShareSum[]>(() => {
    const outgoing: ShareSum[] = [
      ...this.spentByPurpose(),
      { purpose: 'SAVED', amount: Math.max(0, this.saved()) },
      { purpose: 'LENT', amount: Math.max(0, this.lent()) },
    ];
    const unspent = this.sums().income - this.sumOf(outgoing);
    return [...outgoing, { purpose: 'UNSPENT', amount: Math.max(0, unspent) }];
  });
  private readonly saved = computed(() =>
    this.operations().reduce((sum, operation) => sum + this.financeService.savingsOf(operation), 0),
  );
  private readonly lent = computed(() =>
    this.operations().reduce((sum, operation) => sum + this.lentBy(operation), 0),
  );
  private readonly parts = computed(() =>
    this.operations().flatMap((operation) => this.spendingService.partsOf(operation)),
  );
  readonly spentByPurpose = computed<PurposeSum[]>(() =>
    EXPENSE_PURPOSES.map((purpose) => ({
      purpose,
      amount: this.sumOf(this.parts().filter((part) => part.purpose === purpose)),
    })),
  );
  readonly spentByKind = computed<SpentKind[]>(() =>
    this.financeService
      .kinds()
      .map((kind) => ({
        kind,
        amount: this.spentOnKind(kind.id),
      }))
      .filter(({ amount }) => amount > 0)
      .sort((first, second) => second.amount - first.amount),
  );

  spentOnKind(kindId: string): number {
    return this.sumOf(this.parts().filter((part) => part.kindId === kindId));
  }

  poolsOfAccount(accountId: string): Pools {
    return this.poolsOf(this.changes().filter((change) => change.accountId === accountId));
  }

  assignmentsOf(accountId: string): readonly Assignment[] {
    return this.financeService
      .assignments()
      .filter(
        (assignment) =>
          assignment.accountId === accountId && this.periodService.contains(assignment.date),
      )
      .sort((first, second) => second.date.localeCompare(first.date));
  }

  sumsIn(period: Period): PeriodSums {
    const operations = this.operationsIn(period);
    return {
      income: this.sumOf(operations.filter((operation) => operation.type === 'INCOME')),
      spent: operations.reduce(
        (sum, operation) => sum + this.spendingService.amountOf(operation),
        0,
      ),
      saved: operations.reduce(
        (sum, operation) => sum + this.financeService.savingsOf(operation),
        0,
      ),
      left: this.poolsOf(this.changesIn(period)).total,
    };
  }

  operationsIn(period: Period): readonly Operation[] {
    return this.financeService
      .operations()
      .filter((operation) => this.periodService.includes(period, operation.date));
  }

  private changesIn(period: Period): readonly PoolChange[] {
    const everydayIds = this.financeService
      .accounts()
      .filter((account) => this.financeService.isEveryday(account))
      .map((account) => account.id);
    const assigned = this.financeService
      .assignments()
      .filter((assignment) => this.periodService.includes(period, assignment.date))
      .flatMap((assignment) => this.changesOfAssignment(assignment));
    return this.operationsIn(period)
      .flatMap((operation) => this.changesOfOperation(operation))
      .concat(assigned)
      .filter(({ accountId, amount }) => everydayIds.includes(accountId ?? '') && amount !== 0);
  }

  private changesOfOperation(operation: Operation): PoolChange[] {
    const { type, fromId, toId, amount, purpose } = operation;
    if (this.spendingService.isSpending(operation)) {
      return this.spendingService.partsOf(operation).map((part) => ({
        accountId: fromId ?? toId,
        purpose: part.purpose,
        amount: -part.amount,
      }));
    }
    if (type === 'INCOME') {
      return [{ accountId: toId, purpose, amount }];
    }
    const boughtForMe = this.financeService.operationOf(operation.debtId ?? '');
    if (type === 'PAID_BACK' && boughtForMe && this.spendingService.isBoughtForMe(boughtForMe)) {
      return this.paidBackChanges(operation, boughtForMe);
    }
    const moved = this.financeService.movedAmountOf(operation);
    return [
      { accountId: fromId, purpose: 'UNKNOWN', amount: -moved },
      { accountId: toId, purpose: 'UNKNOWN', amount: moved },
    ];
  }

  private paidBackChanges(paidBack: Operation, boughtForMe: Operation): PoolChange[] {
    let left = paidBack.amount;
    return EXPENSE_PURPOSES.map((purpose, index) => {
      const share = this.sumOf(boughtForMe.parts.filter((part) => part.purpose === purpose));
      const last = index === EXPENSE_PURPOSES.length - 1;
      const amount = last ? left : Math.round((paidBack.amount * share) / boughtForMe.amount);
      left -= amount;
      return { accountId: paidBack.fromId, purpose, amount: -amount };
    });
  }

  private lentBy(operation: Operation): number {
    if (operation.type === 'LENT') {
      return this.financeService.movedAmountOf(operation);
    }
    return operation.type === 'RETURNED' ? -operation.amount : 0;
  }

  private changesOfAssignment({ accountId, purpose, amount }: Assignment): PoolChange[] {
    return [
      { accountId, purpose, amount },
      { accountId, purpose: 'UNKNOWN', amount: -amount },
    ];
  }

  private poolsOf(changes: readonly PoolChange[]): Pools {
    const of = (purpose: Purpose) =>
      this.sumOf(changes.filter((change) => change.purpose === purpose));
    return {
      MUST: of('MUST'),
      WANT: of('WANT'),
      UNKNOWN: of('UNKNOWN'),
      total: this.sumOf(changes),
    };
  }

  private sumOf(items: readonly { readonly amount: number }[]): number {
    return items.reduce((sum, item) => sum + item.amount, 0);
  }
}
