import { Injectable, signal } from '@angular/core';
import { ExpensePurpose, OperationType, RecurringType } from '../data/finance-models';

export interface AssignmentStart {
  readonly accountId: string;
  readonly purpose?: ExpensePurpose;
  readonly amount?: number;
}

export type OpenFinanceDialog =
  | { readonly kind: 'assignment'; readonly id: null; readonly start: AssignmentStart }
  | { readonly kind: 'details'; readonly id: string }
  | { readonly kind: 'operation'; readonly id: string | null; readonly type: OperationType }
  | { readonly kind: 'phoneExpense'; readonly id: string }
  | { readonly kind: 'debt'; readonly id: string }
  | { readonly kind: 'settlement'; readonly id: string; readonly settlementId: string | null }
  | { readonly kind: 'account'; readonly id: string | null }
  | { readonly kind: 'expenseKind'; readonly id: string | null }
  | { readonly kind: 'deposit'; readonly id: string }
  | { readonly kind: 'limits'; readonly id: null }
  | { readonly kind: 'refund'; readonly id: string; readonly refundId: string | null }
  | { readonly kind: 'recurring'; readonly id: string | null; readonly type: RecurringType }
  | { readonly kind: 'recurringMonth'; readonly id: string }
  | {
      readonly kind: 'expenseTemplate';
      readonly id: string | null;
      readonly expenseId: string | null;
    }
  | { readonly kind: 'goal'; readonly id: string }
  | { readonly kind: 'goalForm'; readonly id: string | null }
  | { readonly kind: 'goalEntry'; readonly id: string; readonly entryId: string | null }
  | { readonly kind: 'heroKinds'; readonly id: null };

@Injectable({ providedIn: 'root' })
export class FinanceDialogService {
  private readonly opened = signal<OpenFinanceDialog | null>(null);

  readonly current = this.opened.asReadonly();

  openOperation(id: string): void {
    this.opened.set({ kind: 'details', id });
  }

  addOperation(type: OperationType): void {
    this.opened.set({ kind: 'operation', id: null, type });
  }

  editOperation(id: string): void {
    this.opened.set({ kind: 'operation', id, type: 'EXPENSE' });
  }

  completePhoneExpense(id: string): void {
    this.opened.set({ kind: 'phoneExpense', id });
  }

  openDebt(id: string): void {
    this.opened.set({ kind: 'debt', id });
  }

  settleDebt(id: string): void {
    this.opened.set({ kind: 'settlement', id, settlementId: null });
  }

  editSettlement(id: string, settlementId: string): void {
    this.opened.set({ kind: 'settlement', id, settlementId });
  }

  openAccount(id: string | null): void {
    this.opened.set({ kind: 'account', id });
  }

  openExpenseKind(id: string | null): void {
    this.opened.set({ kind: 'expenseKind', id });
  }

  assign(start: AssignmentStart): void {
    this.opened.set({ kind: 'assignment', id: null, start });
  }

  endDeposit(id: string): void {
    this.opened.set({ kind: 'deposit', id });
  }

  refund(expenseId: string): void {
    this.opened.set({ kind: 'refund', id: expenseId, refundId: null });
  }

  editRefund(expenseId: string, refundId: string): void {
    this.opened.set({ kind: 'refund', id: expenseId, refundId });
  }

  openRecurring(type: RecurringType, id: string | null): void {
    this.opened.set({ kind: 'recurring', id, type });
  }

  correctMonth(id: string): void {
    this.opened.set({ kind: 'recurringMonth', id });
  }

  openExpenseTemplate(id: string | null): void {
    this.opened.set({ kind: 'expenseTemplate', id, expenseId: null });
  }

  saveAsTemplate(expenseId: string): void {
    this.opened.set({ kind: 'expenseTemplate', id: null, expenseId });
  }

  openGoal(id: string): void {
    this.opened.set({ kind: 'goal', id });
  }

  editGoal(id: string | null): void {
    this.opened.set({ kind: 'goalForm', id });
  }

  putAside(goalId: string, entryId: string | null): void {
    this.opened.set({ kind: 'goalEntry', id: goalId, entryId });
  }

  setLimits(): void {
    this.opened.set({ kind: 'limits', id: null });
  }

  chooseHeroKinds(): void {
    this.opened.set({ kind: 'heroKinds', id: null });
  }

  close(): void {
    this.opened.set(null);
  }
}
