import { Injectable, signal } from '@angular/core';
import { ExpensePurpose, OperationType } from '../data/finance-models';

export interface AssignmentStart {
  readonly accountId: string;
  readonly purpose?: ExpensePurpose;
  readonly amount?: number;
}

export type OpenFinanceDialog =
  | { readonly kind: 'assignment'; readonly id: null; readonly start: AssignmentStart }
  | { readonly kind: 'details'; readonly id: string }
  | { readonly kind: 'operation'; readonly id: string | null; readonly type: OperationType }
  | { readonly kind: 'debt'; readonly id: string }
  | { readonly kind: 'settlement'; readonly id: string; readonly settlementId: string | null }
  | { readonly kind: 'account'; readonly id: string | null }
  | { readonly kind: 'expenseKind'; readonly id: string | null }
  | { readonly kind: 'deposit'; readonly id: string }
  | { readonly kind: 'limits'; readonly id: null }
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
