import { Injectable, computed, inject, signal } from '@angular/core';
import { ClockService } from '@home-app/shell';
import { Operation } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import {
  DraftErrors,
  OperationDraft,
  OperationDraftService,
} from '../dialog/operation-draft.service';
import { ExpenseTextService, UnderstoodExpense } from './expense-text.service';
import { TemplateExpenseService } from './template-expense.service';
import { UnderstoodDraftService } from './understood-draft.service';

export interface QuickItem {
  readonly place: number;
  readonly expense: UnderstoodExpense;
  readonly errors: DraftErrors;
  readonly operation: Operation;
}

export interface QuickGroup {
  readonly places: readonly number[];
  readonly items: readonly QuickItem[];
  readonly errors: DraftErrors;
  readonly operation: Operation;
}

const SEPARATOR = ';';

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
  private readonly removedPlaces = signal<ReadonlySet<number>>(new Set());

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

  readonly many = computed(() => !this.template() && this.written().includes(SEPARATOR));
  private readonly pieces = computed(() =>
    this.written()
      .split(SEPARATOR)
      .map((piece) => piece.trim())
      .filter((piece) => piece.length > 0),
  );
  readonly items = computed<QuickItem[]>(() => {
    const today = this.clockService.today();
    const writtenParts = this.pieces().map((piece) =>
      this.expenseTextService.writtenIn(piece, today),
    );
    const sharedDate = writtenParts.find((written) => written.date)?.date;
    const sharedFromId = writtenParts.find((written) => written.fromId)?.fromId;
    return this.pieces()
      .map((piece, place) => {
        const understood = this.expenseTextService.understand(piece, today);
        const written = writtenParts[place];
        const expense: UnderstoodExpense = {
          ...understood,
          ...(!written.date && sharedDate && { date: sharedDate }),
          ...(!written.fromId && sharedFromId && { fromId: sharedFromId }),
        };
        const draft = this.understoodDraftService.draftOf(expense);
        const errors = this.operationDraftService.errors(draft);
        const operation = this.operationDraftService.operation(draft, crypto.randomUUID());
        return { place, expense, errors, operation };
      })
      .filter(({ place }) => !this.removedPlaces().has(place));
  });

  readonly groups = computed<QuickGroup[]>(() => {
    const keys = [...new Set(this.items().map(({ expense }) => this.groupKeyOf(expense)))];
    return keys.map((key) => {
      const items = this.items().filter(({ expense }) => this.groupKeyOf(expense) === key);
      const [first] = items;
      const errors =
        items.map((item) => item.errors).find((found) => Object.keys(found).length) ?? {};
      const operation = items.length === 1 ? first.operation : this.joinedOperation(items);
      return { places: items.map(({ place }) => place), items, errors, operation };
    });
  });

  removeGroup(group: QuickGroup): void {
    this.removedPlaces.update((places) => new Set([...places, ...group.places]));
  }

  private groupKeyOf({ date, fromId }: UnderstoodExpense): string {
    return `${date}|${fromId}`;
  }

  private joinedOperation(items: readonly QuickItem[]): Operation {
    const [first] = items;
    const titles = items.map(({ expense }) => expense.title.trim());
    const firstWords = titles.map((title) => title.split(/\s+/)[0]?.toLocaleLowerCase() ?? '');
    const shared = firstWords.every((word) => word && word === firstWords[0]);
    const sharedWord = shared ? titles[0].split(/\s+/)[0] : '';
    const shop = items.map(({ expense }) => expense.shop).find((found) => found) ?? '';
    const parts = items.map(({ expense }, place) => ({
      id: crypto.randomUUID(),
      kindId: expense.kindId,
      purpose: expense.purpose,
      amount: expense.amount,
      name: shared ? titles[place].slice(sharedWord.length).trim() : titles[place],
    }));
    const draft = {
      ...this.understoodDraftService.draftOf(first.expense),
      title: sharedWord || shop,
      shop,
      several: true,
      parts,
    };
    return this.operationDraftService.operation(draft, crypto.randomUUID());
  }

  write(text: string): void {
    this.removedPlaces.set(new Set());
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
    this.removedPlaces.set(new Set());
    this.operationId.set(crypto.randomUUID());
  }
}
