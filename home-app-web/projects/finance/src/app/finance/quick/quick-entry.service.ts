import { Injectable, computed, inject, signal } from '@angular/core';
import { ClockService } from '@home-app/shell';
import { ExpenseTemplate, Operation } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { OperationDraft, OperationDraftService } from '../dialog/operation-draft.service';
import { MoneyService } from '../shared/money.service';
import { ExpenseTextService, UnderstoodExpense } from './expense-text.service';

@Injectable({ providedIn: 'root' })
export class QuickEntryService {
  private readonly financeService = inject(FinanceService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly operationDraftService = inject(OperationDraftService);
  private readonly expenseTextService = inject(ExpenseTextService);
  private readonly moneyService = inject(MoneyService);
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
      ? this.filledFrom(template)
      : this.expenseTextService.understand(this.written());
    return { ...start, ...this.corrections() };
  });

  private readonly draft = computed<OperationDraft>(() => {
    const { kindId, purpose, ...details } = this.expense();
    const part = { ...this.operationDraftService.emptyPart(), kindId, purpose };
    return { ...this.operationDraftService.empty('EXPENSE'), ...details, parts: [part] };
  });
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

  private filledFrom(template: ExpenseTemplate): UnderstoodExpense {
    const { title, shop, purpose } = template;
    const account = this.financeService
      .activeAccounts()
      .find(({ id }) => id === template.accountId);
    const kind = this.financeService.activeKinds().find(({ id }) => id === template.kindId);
    return {
      title,
      shop,
      amount: this.moneyService.fieldText(template.amount),
      date: this.clockService.today(),
      fromId: account?.id ?? '',
      kindId: kind?.id ?? '',
      purpose: kind ? purpose : '',
    };
  }
}
