import { Injectable, computed, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { TranslocoService } from '@jsverse/transloco';
import { Observable, catchError, forkJoin, map, of, switchMap, tap, throwError } from 'rxjs';
import { FinanceApiService } from './finance-api.service';
import { FinancePlanService } from './finance-plan.service';
import {
  EVERYDAY_ACCOUNT_TYPES,
  Account,
  Assignment,
  ExpenseKind,
  HeroKinds,
  MonthlyLimits,
  Operation,
  BookedMonth,
  RecurringExpense,
  RecurringIncome,
  WaitingMonth,
} from './finance-models';

export type FinanceLoading = 'LOADING' | 'READY' | 'FAILED';

export interface DepositReturn {
  readonly depositId: string;
  readonly transferId: string;
  readonly interestId: string;
  readonly toId: string;
  readonly amount: number;
  readonly interest: number;
  readonly date: string;
  readonly interestTitle: string;
}

export interface KindSettings {
  readonly heroKinds: HeroKinds;
  readonly monthlyLimits: MonthlyLimits;
}

@Injectable({ providedIn: 'root' })
export class FinanceService {
  private readonly financeApiService = inject(FinanceApiService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly translocoService = inject(TranslocoService);

  private readonly currentLoading = signal<FinanceLoading>('LOADING');
  private readonly storedAccounts = signal<readonly Account[]>([]);
  private readonly storedKinds = signal<readonly ExpenseKind[]>([]);
  private readonly storedOperations = signal<readonly Operation[]>([]);
  private readonly storedAssignments = signal<readonly Assignment[]>([]);
  private readonly storedMonthlyLimits = signal<MonthlyLimits>({ want: null, kinds: [] });
  private readonly storedHeroKinds = signal<HeroKinds>({ mode: 'BIGGEST', kindIds: [] });
  private readonly cashName = toSignal(
    this.translocoService.selectTranslate<string>('finance.cash'),
    { initialValue: '' },
  );

  readonly loading = this.currentLoading.asReadonly();
  readonly heroKinds = this.storedHeroKinds.asReadonly();
  readonly assignments = this.storedAssignments.asReadonly();
  readonly monthlyLimits = this.storedMonthlyLimits.asReadonly();
  readonly kinds = this.storedKinds.asReadonly();
  readonly accounts = computed(() =>
    this.storedAccounts().map((account) =>
      account.type === 'CASH' ? { ...account, name: this.cashName() } : account,
    ),
  );
  readonly operations = computed(() =>
    [...this.storedOperations()].sort((first, second) => second.date.localeCompare(first.date)),
  );
  readonly activeAccounts = computed(() => this.accounts().filter((account) => !account.archived));
  readonly activeKinds = computed(() => this.kinds().filter((kind) => !kind.archived));
  readonly shops = computed(() => {
    const names = this.operations().map((operation) => operation.shop);
    return [...new Set(names)].filter(Boolean);
  });

  private readonly convertedAmounts = computed(() => {
    const amounts = new Map<string, number>();
    for (const { type, debtId, amount } of this.storedOperations()) {
      if (type === 'EXPENSE' && debtId) {
        amounts.set(debtId, (amounts.get(debtId) ?? 0) + amount);
      }
    }
    return amounts;
  });

  readonly bankAccounts = computed(() =>
    this.accounts().filter((account) => account.type !== 'CASH'),
  );
  readonly ownIcons = computed(() => {
    const icons = [...this.accounts(), ...this.kinds()].map((item) => item.icon);
    return [...new Set(icons)].filter((icon) => icon.startsWith('data:'));
  });

  showsPaidIn(account: Account): boolean {
    return !account.archived && !this.isEveryday(account);
  }

  paidInto(accountId: string): number {
    const payments = this.operations().filter((operation) => !this.isInterest(operation));
    const paid = payments.reduce((sum, operation) => {
      const amount = this.movedAmountOf(operation);
      const incoming = operation.toId === accountId ? amount : 0;
      const outgoing = operation.fromId === accountId ? amount : 0;
      return sum + incoming - outgoing;
    }, 0);
    return Math.max(0, paid);
  }

  movedAmountOf(operation: Operation): number {
    if (operation.type !== 'LENT') {
      return operation.amount;
    }
    return operation.amount - (this.convertedAmounts().get(operation.id) ?? 0);
  }

  isEveryday(account: Account): boolean {
    return EVERYDAY_ACCOUNT_TYPES.includes(account.type);
  }

  accountOf(id: string | null): Account | undefined {
    return this.accounts().find((account) => account.id === id);
  }

  kindOf(id: string): ExpenseKind | undefined {
    return this.kinds().find((kind) => kind.id === id);
  }

  operationOf(id: string): Operation | undefined {
    return this.operations().find((operation) => operation.id === id);
  }

  savingsOf(operation: Operation): number {
    const from = this.accountOf(operation.fromId);
    const to = this.accountOf(operation.toId);
    if (operation.type !== 'TRANSFER' || !from || !to) {
      return 0;
    }
    if (this.isEveryday(from) === this.isEveryday(to)) {
      return 0;
    }
    return this.isEveryday(from) ? operation.amount : -operation.amount;
  }

  accountUses(accountId: string): number {
    const operations = this.operations().filter(
      (operation) => operation.fromId === accountId || operation.toId === accountId,
    );
    const assignments = this.assignments().filter(
      (assignment) => assignment.accountId === accountId,
    );
    const recurringExpenses = this.financePlanService
      .recurringExpenses()
      .filter((recurringExpense) => recurringExpense.accountId === accountId);
    const recurringIncomes = this.financePlanService
      .recurringIncomes()
      .filter((recurringIncome) => recurringIncome.accountId === accountId);
    const templates = this.financePlanService
      .expenseTemplates()
      .filter((template) => template.accountId === accountId);
    const recurring = recurringExpenses.length + recurringIncomes.length;
    return operations.length + assignments.length + recurring + templates.length;
  }

  kindUses(kindId: string): number {
    const operations = this.operations().filter((operation) =>
      operation.parts.some((part) => part.kindId === kindId),
    );
    const recurringExpenses = this.financePlanService
      .recurringExpenses()
      .filter((recurringExpense) => recurringExpense.kindId === kindId);
    const templates = this.financePlanService
      .expenseTemplates()
      .filter((template) => template.kindId === kindId);
    return operations.length + recurringExpenses.length + templates.length;
  }

  load(): void {
    this.currentLoading.set('LOADING');
    this.refresh().subscribe({
      next: () => this.currentLoading.set('READY'),
      error: () => this.currentLoading.set('FAILED'),
    });
  }

  saveOperation(operation: Operation): Observable<Operation> {
    const known = this.operationOf(operation.id) !== undefined;
    const saving = known
      ? this.financeApiService.updateOperation(operation)
      : this.financeApiService.insertOperation(operation);
    return saving.pipe(
      tap((saved) =>
        this.storedOperations.update((operations) =>
          known ? this.withReplaced(operations, saved) : [saved, ...operations],
        ),
      ),
      switchMap((saved) => this.withMovedSettlements(saved)),
    );
  }

  joinOperations(keptId: string, joinedId: string): Observable<Operation> {
    return this.financeApiService
      .joinOperations(keptId, joinedId)
      .pipe(
        tap((joined) =>
          this.storedOperations.update((operations) =>
            this.withReplaced(this.without(operations, joinedId), joined),
          ),
        ),
      );
  }

  removeOperation(id: string): Observable<void> {
    return this.financeApiService
      .removeOperation(id)
      .pipe(
        tap(() =>
          this.storedOperations.update((operations) =>
            this.without(operations, id).filter(
              (operation) => operation.debtId !== id && operation.expenseId !== id,
            ),
          ),
        ),
      );
  }

  saveRecurringExpense(recurringExpense: RecurringExpense): Observable<void> {
    return this.financeApiService
      .saveRecurringExpense(recurringExpense)
      .pipe(switchMap(() => this.refresh()));
  }

  saveRecurringIncome(recurringIncome: RecurringIncome): Observable<void> {
    return this.financeApiService
      .saveRecurringIncome(recurringIncome)
      .pipe(switchMap(() => this.refresh()));
  }

  bookMonth(waitingMonth: WaitingMonth, bookedMonth: BookedMonth): Observable<void> {
    return this.financeApiService
      .bookMonth(waitingMonth, bookedMonth)
      .pipe(switchMap(() => this.refresh()));
  }

  skipMonth(waitingMonth: WaitingMonth): Observable<void> {
    return this.financeApiService.skipMonth(waitingMonth).pipe(switchMap(() => this.refresh()));
  }

  saveAssignment(assignment: Assignment): Observable<void> {
    return this.financeApiService
      .saveAssignment(assignment)
      .pipe(
        tap(() =>
          this.storedAssignments.update((assignments) => [
            assignment,
            ...this.without(assignments, assignment.id),
          ]),
        ),
      );
  }

  removeAssignment(id: string): Observable<void> {
    return this.financeApiService
      .removeAssignment(id)
      .pipe(
        tap(() => this.storedAssignments.update((assignments) => this.without(assignments, id))),
      );
  }

  saveAccount(account: Account): Observable<Account> {
    const known = this.accountOf(account.id) !== undefined;
    const saving = known
      ? this.financeApiService.updateAccount(account)
      : this.financeApiService.insertAccount(account);
    return saving.pipe(
      tap((saved) =>
        this.storedAccounts.update((accounts) =>
          known ? this.withReplaced(accounts, saved) : [...accounts, saved],
        ),
      ),
    );
  }

  moveAccount(movedId: string, targetId: string): Observable<void> {
    const order = this.accounts().map((account) => account.id);
    const others = order.filter((id) => id !== movedId);
    const targetIndex = order.indexOf(targetId);
    return this.saveAccountOrder([
      ...others.slice(0, targetIndex),
      movedId,
      ...others.slice(targetIndex),
    ]);
  }

  removeAccount(id: string): Observable<void> {
    return this.financeApiService
      .removeAccount(id)
      .pipe(tap(() => this.storedAccounts.update((accounts) => this.without(accounts, id))));
  }

  bringBackAccount(account: Account, order: readonly string[]): Observable<void> {
    return this.saveAccount(account).pipe(switchMap(() => this.saveAccountOrder(order)));
  }

  saveHeroKinds(heroKinds: HeroKinds): Observable<void> {
    return this.financeApiService
      .saveHeroKinds(heroKinds)
      .pipe(tap(() => this.storedHeroKinds.set(heroKinds)));
  }

  saveKind(kind: ExpenseKind): Observable<ExpenseKind> {
    const known = this.kindOf(kind.id) !== undefined;
    const saving = known
      ? this.financeApiService.updateKind(kind)
      : this.financeApiService.insertKind(kind);
    return saving.pipe(
      tap((saved) =>
        this.storedKinds.update((kinds) =>
          known ? this.withReplaced(kinds, saved) : [...kinds, saved],
        ),
      ),
    );
  }

  removeKind(id: string): Observable<unknown> {
    return this.financeApiService.removeKind(id).pipe(
      tap(() => {
        this.storedKinds.update((kinds) => this.without(kinds, id));
        this.storedMonthlyLimits.update(({ want, kinds }) => ({
          want,
          kinds: kinds.filter((limit) => limit.kindId !== id),
        }));
      }),
      switchMap(() => this.financeApiService.heroKinds()),
      tap((heroKinds) => this.storedHeroKinds.set(heroKinds)),
    );
  }

  bringBackKind(kind: ExpenseKind, { heroKinds, monthlyLimits }: KindSettings): Observable<void> {
    return this.saveKind(kind).pipe(
      switchMap(() => this.saveHeroKinds(heroKinds)),
      switchMap(() => this.saveMonthlyLimits(monthlyLimits)),
    );
  }

  saveMonthlyLimits(monthlyLimits: MonthlyLimits): Observable<void> {
    return this.financeApiService
      .saveMonthlyLimits(monthlyLimits)
      .pipe(tap(() => this.storedMonthlyLimits.set(monthlyLimits)));
  }

  endDeposit(ending: DepositReturn): Observable<void> {
    const { transferId, interestId, date, interest, interestTitle } = ending;
    const request = {
      transferId,
      interestId,
      date,
      interest,
      interestTitle,
      toAccountId: ending.toId,
      returnedAmount: ending.amount,
    };
    return this.financeApiService
      .endDeposit(ending.depositId, request)
      .pipe(switchMap(() => this.refresh()));
  }

  private withMovedSettlements(saved: Operation): Observable<Operation> {
    if (!this.convertedAmounts().has(saved.id)) {
      return of(saved);
    }
    return this.financeApiService.operations().pipe(
      tap((operations) => this.storedOperations.set(operations)),
      map(() => saved),
    );
  }

  private refresh(): Observable<void> {
    return forkJoin({
      accounts: this.financeApiService.accounts(),
      kinds: this.financeApiService.kinds(),
      operations: this.financeApiService.operations(),
      heroKinds: this.financeApiService.heroKinds(),
      assignments: this.financeApiService.assignments(),
      monthlyLimits: this.financeApiService.monthlyLimits(),
      plans: this.financePlanService.refresh(),
    }).pipe(
      map(({ accounts, kinds, operations, heroKinds, assignments, monthlyLimits }) => {
        this.storedAccounts.set(accounts);
        this.storedKinds.set(kinds);
        this.storedOperations.set(operations);
        this.storedHeroKinds.set(heroKinds);
        this.storedAssignments.set(assignments);
        this.storedMonthlyLimits.set(monthlyLimits);
      }),
    );
  }

  private saveAccountOrder(order: readonly string[]): Observable<void> {
    const before = this.storedAccounts();
    const sorted = [...before].sort(
      (first, second) => order.indexOf(first.id) - order.indexOf(second.id),
    );
    this.storedAccounts.set(sorted);
    return this.financeApiService.saveAccountOrder(order).pipe(
      catchError((problem: unknown) => {
        this.storedAccounts.set(before);
        return throwError(() => problem);
      }),
    );
  }

  private isInterest(operation: Operation): boolean {
    return operation.type === 'INCOME' && operation.source === 'INTEREST';
  }

  private withReplaced<T extends { readonly id: string }>(items: readonly T[], saved: T): T[] {
    return items.map((item) => (item.id === saved.id ? saved : item));
  }

  private without<T extends { readonly id: string }>(items: readonly T[], id: string): T[] {
    return items.filter((item) => item.id !== id);
  }
}
