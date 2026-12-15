import { Injectable, computed, inject, signal } from '@angular/core';
import {
  Account,
  DebtRole,
  ExpenseKind,
  ExpenseMarker,
  ExpensePart,
  MAX_HERO_KINDS,
  Operation,
  OperationType,
  Purpose,
} from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { SpendingService } from '../data/spending.service';
import { DebtService } from '../debts/debt.service';
import { PeriodService } from '../period/period.service';

export type OperationShelf = 'ALL' | OperationType | 'SAVINGS';

export interface OperationFilters {
  readonly accountId: string;
  readonly kindId: string;
  readonly purpose: Purpose | '';
  readonly marker: ExpenseMarker | '';
  readonly debtRole: DebtRole | '';
}

export interface KindSum {
  readonly kind: ExpenseKind;
  readonly amount: number;
}

export interface AccountSpending {
  readonly account: Account;
  readonly amount: number;
}

export interface OperationDay {
  readonly date: string;
  readonly operations: readonly Operation[];
  readonly spending: readonly AccountSpending[];
  readonly spent: number;
}

const NO_FILTERS: OperationFilters = {
  accountId: '',
  kindId: '',
  purpose: '',
  marker: '',
  debtRole: '',
};

@Injectable({ providedIn: 'root' })
export class OperationFiltersService {
  private readonly financeService = inject(FinanceService);
  private readonly debtService = inject(DebtService);
  private readonly periodService = inject(PeriodService);
  private readonly spendingService = inject(SpendingService);

  readonly shelf = signal<OperationShelf>('ALL');
  readonly search = signal('');
  readonly filters = signal<OperationFilters>(NO_FILTERS);

  readonly filtered = computed(() => Object.values(this.filters()).some((value) => value !== ''));
  readonly searching = computed(() => this.search().trim() !== '');

  readonly inPeriod = computed(() =>
    this.financeService
      .operations()
      .filter(
        (operation) =>
          this.periodService.contains(operation.date) &&
          this.financeService.movedAmountOf(operation) > 0,
      ),
  );
  readonly income = computed(() =>
    this.inPeriod()
      .filter((operation) => operation.type === 'INCOME')
      .reduce((sum, operation) => sum + operation.amount, 0),
  );
  readonly spent = computed(() =>
    this.inPeriod().reduce((sum, operation) => sum + this.spendingService.amountOf(operation), 0),
  );
  readonly saved = computed(() =>
    this.inPeriod().reduce((sum, operation) => sum + this.financeService.savingsOf(operation), 0),
  );

  readonly kindSums = computed<KindSum[]>(() => {
    const { mode, kindIds } = this.financeService.heroKinds();
    const sums = this.financeService
      .activeKinds()
      .map((kind) => ({ kind, amount: this.spentOn(kind.id) }))
      .sort((first, second) => second.amount - first.amount);
    if (mode === 'CHOSEN') {
      return sums.filter((sum) => kindIds.includes(sum.kind.id));
    }
    const skipped = mode === 'EXCEPT' ? kindIds : [];
    return sums
      .filter((sum) => sum.amount > 0 && !skipped.includes(sum.kind.id))
      .slice(0, MAX_HERO_KINDS);
  });

  readonly matching = computed(() =>
    (this.searching() ? this.financeService.operations() : this.inPeriod()).filter(
      (operation) =>
        this.financeService.movedAmountOf(operation) > 0 &&
        this.onShelf(operation, this.shelf()) &&
        this.matchesFilters(operation) &&
        this.matchesSearch(operation),
    ),
  );
  readonly days = computed<OperationDay[]>(() => {
    const dates = [...new Set(this.matching().map((operation) => operation.date))];
    return dates.map((date) => {
      const operations = this.matching().filter((operation) => operation.date === date);
      const spending = this.spendingOf(operations);
      const spent = spending.reduce((sum, { amount }) => sum + amount, 0);
      return { date, operations, spending, spent };
    });
  });
  readonly matchingSum = computed(() => {
    if (this.shelf() === 'SAVINGS') {
      return this.matching().reduce(
        (sum, operation) => sum + this.financeService.savingsOf(operation),
        0,
      );
    }
    if (this.matching().every((operation) => this.spendingService.isSpending(operation))) {
      return this.matching()
        .flatMap((operation) => this.spendingService.partsOf(operation))
        .filter((part) => this.matchesPart(part))
        .reduce((sum, part) => sum + part.amount, 0);
    }
    const types = new Set(this.matching().map((operation) => operation.type));
    if (types.size !== 1) {
      return null;
    }
    return this.matching().reduce((sum, operation) => sum + this.matchingAmount(operation), 0);
  });

  incomingTo(accountId: string): number {
    return this.inPeriod()
      .filter((operation) => operation.toId === accountId)
      .reduce((sum, operation) => sum + this.financeService.movedAmountOf(operation), 0);
  }

  outgoingFrom(accountId: string): number {
    return this.inPeriod()
      .filter((operation) => operation.fromId === accountId)
      .reduce((sum, operation) => sum + this.financeService.movedAmountOf(operation), 0);
  }

  usedInPeriod(accountId: string): boolean {
    return this.inPeriod().some(
      (operation) => operation.fromId === accountId || operation.toId === accountId,
    );
  }

  countOf(shelf: OperationShelf): number {
    return this.inPeriod().filter((operation) => this.onShelf(operation, shelf)).length;
  }

  matchingAmount(operation: Operation): number {
    if (!this.spendingService.isSpending(operation)) {
      return this.financeService.movedAmountOf(operation);
    }
    return operation.parts
      .filter((part) => this.matchesPart(part))
      .reduce((sum, part) => sum + part.amount, 0);
  }

  change(change: Partial<OperationFilters>): void {
    this.filters.update((filters) => ({ ...filters, ...change }));
  }

  clear(): void {
    this.filters.set(NO_FILTERS);
  }

  clearEverything(): void {
    this.clear();
    this.search.set('');
    this.shelf.set('ALL');
  }

  private spentOn(kindId: string): number {
    return this.inPeriod()
      .flatMap((operation) => this.spendingService.partsOf(operation))
      .filter((part) => part.kindId === kindId)
      .reduce((sum, part) => sum + part.amount, 0);
  }

  private onShelf(operation: Operation, shelf: OperationShelf): boolean {
    if (shelf === 'SAVINGS') {
      return this.financeService.savingsOf(operation) !== 0;
    }
    if (shelf === 'EXPENSE') {
      return this.spendingService.isSpending(operation);
    }
    return shelf === 'ALL' || operation.type === shelf;
  }

  private matchesPart(part: ExpensePart): boolean {
    const { kindId, purpose } = this.filters();
    return (!kindId || part.kindId === kindId) && (!purpose || part.purpose === purpose);
  }

  private matchesFilters(operation: Operation): boolean {
    const { accountId, kindId, purpose, marker, debtRole } = this.filters();
    if (accountId && operation.fromId !== accountId && operation.toId !== accountId) {
      return false;
    }
    if (marker && !operation.markers.includes(marker)) {
      return false;
    }
    if (debtRole && this.debtService.roleOf(operation) !== debtRole) {
      return false;
    }
    if (this.spendingService.isSpending(operation)) {
      return operation.parts.some((part) => this.matchesPart(part));
    }
    return !kindId && (!purpose || (operation.type === 'INCOME' && operation.purpose === purpose));
  }

  private matchesSearch(operation: Operation): boolean {
    const searched = this.search().trim().toLocaleLowerCase();
    const accounts = [operation.fromId, operation.toId].map(
      (id) => this.financeService.accountOf(id)?.name ?? '',
    );
    const parts = operation.parts.flatMap((part) => [
      part.name,
      this.financeService.kindOf(part.kindId)?.name ?? '',
    ]);
    const loan = this.debtService.debtOf(operation.debtId ?? operation.id)?.loan;
    const texts = [
      operation.title,
      this.financeService.operationOf(operation.expenseId ?? '')?.title ?? '',
      operation.shop,
      operation.description,
      loan?.person ?? '',
      loan?.title ?? '',
      ...accounts,
      ...parts,
    ];
    return texts.some((text) => text.toLocaleLowerCase().includes(searched));
  }

  private spendingOf(operations: readonly Operation[]): AccountSpending[] {
    const spentFrom = new Map<string, number>();
    operations
      .filter((operation) => this.spendingService.isSpending(operation))
      .forEach((operation) => {
        const accountId = operation.type === 'REFUND' ? operation.toId : operation.fromId;
        const amount = this.spendingService.amountOf(operation);
        if (accountId) {
          spentFrom.set(accountId, (spentFrom.get(accountId) ?? 0) + amount);
        }
      });
    return this.financeService
      .accounts()
      .map((account) => ({ account, amount: spentFrom.get(account.id) ?? 0 }))
      .filter(({ amount }) => amount !== 0);
  }
}
