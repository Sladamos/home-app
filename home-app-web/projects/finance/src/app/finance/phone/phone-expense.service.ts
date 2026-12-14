import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { EMPTY, Observable, catchError, concat, tap } from 'rxjs';
import { FinanceApiService } from '../data/finance-api.service';
import { Operation, PhoneExpense } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import {
  DraftErrors,
  OperationDraft,
  OperationDraftService,
} from '../dialog/operation-draft.service';
import { ExpenseTextService, UnderstoodExpense } from '../quick/expense-text.service';
import { TemplateExpenseService } from '../quick/template-expense.service';
import { UnderstoodDraftService } from '../quick/understood-draft.service';
import { FinanceSavingService } from '../shared/finance-saving.service';

export const MISSING_FIELDS = ['amount', 'kind', 'purpose', 'from'] as const;

export type MissingField = (typeof MISSING_FIELDS)[number];

export interface ReadPhoneExpense extends PhoneExpense {
  readonly draft: OperationDraft;
  readonly operation: Operation;
  readonly missing: readonly MissingField[];
}

@Injectable({ providedIn: 'root' })
export class PhoneExpenseService {
  private readonly financeApiService = inject(FinanceApiService);
  private readonly financeService = inject(FinanceService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly financeSavingService = inject(FinanceSavingService);
  private readonly expenseTextService = inject(ExpenseTextService);
  private readonly templateExpenseService = inject(TemplateExpenseService);
  private readonly understoodDraftService = inject(UnderstoodDraftService);
  private readonly operationDraftService = inject(OperationDraftService);
  private readonly toastService = inject(ToastService);

  private readonly stored = signal<readonly PhoneExpense[]>([]);
  private readonly skipped = signal<ReadonlySet<string>>(new Set());

  readonly waiting = computed<readonly ReadPhoneExpense[]>(() =>
    this.stored()
      .filter(({ id }) => !this.skipped().has(id))
      .map((phoneExpense) => this.read(phoneExpense)),
  );
  readonly ready = computed(() => this.waiting().filter(({ missing }) => missing.length === 0));

  check(): void {
    this.financeApiService
      .phoneExpenses()
      .pipe(catchError(() => EMPTY))
      .subscribe((phoneExpenses) => {
        const unsaved = phoneExpenses.filter(({ id }) => !this.financeService.operationOf(id));
        this.stored.set(unsaved);
      });
  }

  waitingOf(id: string | null): ReadPhoneExpense | undefined {
    return this.waiting().find((phoneExpense) => phoneExpense.id === id);
  }

  approve(phoneExpenses: readonly ReadPhoneExpense[]): void {
    const saving = phoneExpenses.map(({ operation }) => this.saving(operation));
    this.financeSavingService.save(concat(...saving), () =>
      this.toastService.show({ messageKey: 'finance.toast.saved' }),
    );
  }

  forget(id: string): void {
    this.stored.update((phoneExpenses) => phoneExpenses.filter((waiting) => waiting.id !== id));
  }

  skip(id: string): void {
    this.skipped.update((skipped) => new Set(skipped).add(id));
    this.toastService.show({
      messageKey: 'finance.phone.skipped',
      undo: () => this.bringBack(id),
      gone: () => this.remove(id),
    });
  }

  private saving(operation: Operation): Observable<Operation> {
    return this.financeService.saveOperation(operation).pipe(tap(() => this.forget(operation.id)));
  }

  private remove(id: string): void {
    this.financeApiService.removePhoneExpense(id).subscribe({
      next: () => {
        this.forget(id);
        this.bringBack(id);
      },
      error: () => this.bringBack(id),
    });
  }

  private bringBack(id: string): void {
    this.skipped.update((skipped) => new Set([...skipped].filter((other) => other !== id)));
  }

  private read(phoneExpense: PhoneExpense): ReadPhoneExpense {
    const expense = this.expenseOf(phoneExpense);
    const draft = this.understoodDraftService.draftOf(expense);
    const errors = this.operationDraftService.errors(draft);
    return {
      ...phoneExpense,
      draft,
      operation: this.operationDraftService.operation(draft, phoneExpense.id),
      missing: this.missingIn(errors),
    };
  }

  private expenseOf({ text, writtenOn }: PhoneExpense): UnderstoodExpense {
    const describing = this.expenseTextService.describingWordsOf(text).join(' ');
    const template = this.financePlanService
      .expenseTemplates()
      .find(({ title }) => this.expenseTextService.plainWordsOf(title).join(' ') === describing);
    if (!template) {
      return this.expenseTextService.understand(text, writtenOn);
    }
    const filled = this.templateExpenseService.expenseOn(writtenOn, template);
    return { ...filled, ...this.expenseTextService.writtenIn(text, writtenOn) };
  }

  private missingIn(errors: DraftErrors): readonly MissingField[] {
    const missing = MISSING_FIELDS.filter((field) => errors[field]);
    return missing.includes('kind') ? missing.filter((field) => field !== 'purpose') : missing;
  }
}
