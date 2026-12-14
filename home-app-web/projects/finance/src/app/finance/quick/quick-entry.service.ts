import { Injectable, computed, inject, signal } from '@angular/core';
import { ClockService } from '@home-app/shell';
import { Operation } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { OperationDraft, OperationDraftService } from '../dialog/operation-draft.service';
import { ExpenseTextService, UnderstoodExpense } from './expense-text.service';
import { TemplateExpenseService } from './template-expense.service';
import { UnderstoodDraftService } from './understood-draft.service';

@Injectable({ providedIn: 'root' })
export class QuickEntryService {
  private readonly financePlanService = inject(FinancePlanService);
  private readonly operationDraftService = inject(OperationDraftService);
  private readonly expenseTextService = inject(ExpenseTextService);
  private readonly templateExpenseService = inject(TemplateExpenseService);
  private readonly understoodDraftService = inject(UnderstoodDraftService);
  private readonly clockService = inject(ClockService);

  private readonly written = signal('');
  private readonly templateId = signal<string | null>(null);
  private readonly corrections = signal<Partial<UnderstoodExpense>>({});
  private readonly operationId = signal<string>(crypto.randomUUID());

  readonly template = computed(() => this.financePlanService.expenseTemplateOf(this.templateId()));
  readonly text = computed(() => this.template()?.title ?? this.written());
  readonly started = computed(() => !!this.template() || !!this.written().trim());
  readonly corrected = computed(() => Object.keys(this.corrections()).length > 0);
  readonly changed = computed(() => !!this.written().trim() || this.corrected());
  readonly expense = computed<UnderstoodExpense>(() => {
    const template = this.template();
    const start = template
      ? this.templateExpenseService.expenseOn(this.clockService.today(), template)
      : this.expenseTextService.understand(this.written());
    return { ...start, ...this.corrections() };
  });

  private readonly draft = computed<OperationDraft>(() =>
    this.understoodDraftService.draftOf(this.expense()),
  );
  readonly errors = computed(() => this.operationDraftService.errors(this.draft()));
  readonly operation = computed<Operation>(() =>
    this.operationDraftService.operation(this.draft(), this.operationId()),
  );

  write(text: string): void {
    this.written.set(text);
    if (!text.trim()) {
      this.corrections.set({});
    }
  }

  correct(correction: Partial<UnderstoodExpense>): void {
    this.corrections.update((corrections) => ({ ...corrections, ...correction }));
  }

  use(templateId: string): void {
    const written = this.expenseTextService.writtenIn(this.written());
    this.clear();
    this.templateId.set(templateId);
    this.corrections.set(written);
  }

  clear(): void {
    this.written.set('');
    this.templateId.set(null);
    this.corrections.set({});
    this.operationId.set(crypto.randomUUID());
  }
}
