import { Injectable, signal } from '@angular/core';

export type OpenFinanceDialog =
  | { readonly kind: 'details'; readonly id: string }
  | { readonly kind: 'operation'; readonly id: string | null }
  | { readonly kind: 'account'; readonly id: string | null }
  | { readonly kind: 'expenseKind'; readonly id: string | null }
  | { readonly kind: 'deposit'; readonly id: string }
  | { readonly kind: 'heroKinds'; readonly id: null };

@Injectable({ providedIn: 'root' })
export class FinanceDialogService {
  private readonly opened = signal<OpenFinanceDialog | null>(null);

  readonly current = this.opened.asReadonly();

  openOperation(id: string): void {
    this.opened.set({ kind: 'details', id });
  }

  addOperation(): void {
    this.opened.set({ kind: 'operation', id: null });
  }

  editOperation(id: string): void {
    this.opened.set({ kind: 'operation', id });
  }

  openAccount(id: string | null): void {
    this.opened.set({ kind: 'account', id });
  }

  openExpenseKind(id: string | null): void {
    this.opened.set({ kind: 'expenseKind', id });
  }

  endDeposit(id: string): void {
    this.opened.set({ kind: 'deposit', id });
  }

  chooseHeroKinds(): void {
    this.opened.set({ kind: 'heroKinds', id: null });
  }

  close(): void {
    this.opened.set(null);
  }
}
