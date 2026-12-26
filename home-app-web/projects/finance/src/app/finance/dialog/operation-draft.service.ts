import { Injectable, inject } from '@angular/core';
import { ClockService } from '@home-app/shell';
import {
  ExpenseMarker,
  ExpensePart,
  ExpensePurpose,
  IncomeSource,
  Operation,
  OperationType,
  Purpose,
} from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { MoneyService } from '../shared/money.service';

export interface PartDraft {
  readonly id: string;
  readonly kindId: string;
  readonly name: string;
  readonly purpose: ExpensePurpose | '';
  readonly amount: string;
}

export type DraftEdit = (draft: OperationDraft) => OperationDraft;

export interface OperationDraft {
  readonly type: OperationType;
  readonly amount: string;
  readonly date: string;
  readonly title: string;
  readonly description: string;
  readonly fromId: string;
  readonly toId: string;
  readonly purpose: Purpose;
  readonly source: IncomeSource;
  readonly shop: string;
  readonly markers: readonly ExpenseMarker[];
  readonly several: boolean;
  readonly bought: boolean;
  readonly parts: readonly PartDraft[];
  readonly person: string;
  readonly dueDate: string;
}

export interface DraftErrors {
  readonly amount?: string;
  readonly date?: string;
  readonly title?: string;
  readonly from?: string;
  readonly to?: string;
  readonly kind?: string;
  readonly purpose?: string;
  readonly parts?: string;
  readonly person?: string;
  readonly dueDate?: string;
}

const TYPES_TAKING_MONEY: readonly OperationType[] = ['EXPENSE', 'TRANSFER', 'LENT', 'PAID_BACK'];
const TYPES_GIVING_MONEY: readonly OperationType[] = [
  'INCOME',
  'TRANSFER',
  'BORROWED',
  'RETURNED',
  'REFUND',
];

@Injectable({ providedIn: 'root' })
export class OperationDraftService {
  private readonly financeService = inject(FinanceService);
  private readonly moneyService = inject(MoneyService);
  private readonly clockService = inject(ClockService);

  empty(type: OperationType): OperationDraft {
    const accounts = this.financeService.activeAccounts();
    const main = accounts.find((account) => account.type === 'CURRENT') ?? accounts[0];
    const mainId = main?.id ?? '';
    return {
      type,
      amount: '',
      date: this.clockService.today(),
      title: '',
      description: '',
      fromId: this.needsFrom(type) ? mainId : '',
      toId: this.needsTo(type) && type !== 'TRANSFER' ? mainId : '',
      purpose: 'UNKNOWN',
      source: 'SALARY',
      shop: '',
      markers: [],
      several: false,
      bought: false,
      parts: [this.emptyPart()],
      person: '',
      dueDate: '',
    };
  }

  emptyPart(): PartDraft {
    return { id: crypto.randomUUID(), kindId: '', name: '', purpose: '', amount: '' };
  }

  of(operation: Operation): OperationDraft {
    const { type, date, description, purpose, source, shop, markers, person, dueDate } = operation;
    const [first] = operation.parts;
    const several = operation.parts.length > 1 || (!!first?.name && !!operation.title);
    const bought = operation.type === 'BORROWED' && !operation.toId && operation.parts.length > 0;
    const parts = operation.parts.map((part) => ({
      ...part,
      id: crypto.randomUUID(),
      amount: this.moneyService.fieldText(part.amount),
    }));
    return {
      type,
      date,
      description,
      purpose,
      source,
      shop,
      markers,
      person,
      dueDate,
      several,
      bought,
      amount: this.moneyService.fieldText(operation.amount),
      title: several ? operation.title : operation.title || (first?.name ?? ''),
      fromId: operation.fromId ?? '',
      toId: operation.toId ?? '',
      parts: parts.length > 0 ? parts : [this.emptyPart()],
    };
  }

  needsFrom(type: OperationType): boolean {
    return TYPES_TAKING_MONEY.includes(type);
  }

  needsTo(type: OperationType): boolean {
    return TYPES_GIVING_MONEY.includes(type);
  }

  withSeveral(draft: OperationDraft, several: boolean): OperationDraft {
    const [first] = draft.parts;
    if (several === draft.several) {
      return draft;
    }
    if (!several) {
      const sum = this.sumOf(draft);
      const counted = sum > 0 && sum !== this.moneyService.centsOf(draft.amount);
      const amount = counted ? this.moneyService.fieldText(sum) : draft.amount;
      return { ...draft, several, amount, title: draft.title || first.name };
    }
    const splitBefore =
      draft.parts.length > 1 && this.sumOf(draft) === this.moneyService.centsOf(draft.amount);
    if (splitBefore) {
      return { ...draft, several, title: draft.title === first.name ? '' : draft.title };
    }
    const moved = { ...first, name: draft.title, amount: draft.amount };
    return { ...draft, several, title: '', parts: [moved, this.emptyPart()] };
  }

  totalOf(draft: OperationDraft): number {
    return this.isSplit(draft) ? this.sumOf(draft) : (this.moneyService.centsOf(draft.amount) ?? 0);
  }

  sumOf(draft: OperationDraft): number {
    const amounts = draft.parts.map((part) => this.moneyService.centsOf(part.amount) ?? 0);
    return amounts.reduce((sum, amount) => sum + amount, 0);
  }

  isSplit(draft: OperationDraft): boolean {
    return this.isPurchase(draft) && draft.several;
  }

  isPurchase(draft: OperationDraft): boolean {
    return draft.type === 'EXPENSE' || this.isBoughtForMe(draft);
  }

  isBoughtForMe({ type, bought }: OperationDraft): boolean {
    return type === 'BORROWED' && bought;
  }

  needsAccountTo(draft: OperationDraft): boolean {
    return this.needsTo(draft.type) && !this.isBoughtForMe(draft);
  }

  isUsed(part: PartDraft, draft: OperationDraft): boolean {
    return (
      draft.parts.length === 1 || [part.kindId, part.name.trim(), part.amount.trim()].some(Boolean)
    );
  }

  errors(draft: OperationDraft): DraftErrors {
    const { type } = draft;
    const one = this.isPurchase(draft) && !draft.several;
    const loan = type === 'LENT' || type === 'BORROWED';
    const [first] = draft.parts;
    return this.withoutEmpty({
      amount:
        this.isSplit(draft) || this.moneyService.centsOf(draft.amount)
          ? undefined
          : 'finance.error.amount',
      title: type === 'INCOME' && !draft.title.trim() ? 'finance.error.title' : undefined,
      from: this.needsFrom(type) && !draft.fromId ? 'finance.error.account' : undefined,
      to: this.targetError(draft),
      kind: one && !first.kindId ? 'finance.choose' : undefined,
      purpose: one && !first.purpose ? 'finance.choose' : undefined,
      parts: this.isSplit(draft) ? this.partsError(draft) : undefined,
      person: loan && !draft.person.trim() ? 'finance.error.person' : undefined,
      dueDate:
        loan && draft.dueDate && draft.dueDate < draft.date ? 'finance.error.dueDate' : undefined,
    });
  }

  withoutEmpty(errors: DraftErrors): DraftErrors {
    return Object.fromEntries(Object.entries(errors).filter(([, error]) => error));
  }

  operation(draft: OperationDraft, id: string): Operation {
    const { type } = draft;
    const expense = this.isPurchase(draft);
    return {
      id,
      type,
      date: draft.date,
      title: draft.title.trim(),
      description: draft.description.trim(),
      amount: this.totalOf(draft),
      fromId: this.needsFrom(type) ? draft.fromId : null,
      toId: this.needsAccountTo(draft) ? draft.toId : null,
      purpose: draft.purpose,
      source: draft.source,
      shop: expense ? draft.shop.trim() : '',
      markers: expense ? draft.markers : [],
      parts: expense ? this.partsOf(draft) : [],
      person: draft.person.trim(),
      dueDate: draft.dueDate,
      debtId: null,
      expenseId: null,
    };
  }

  changed(draft: OperationDraft, start: OperationDraft): boolean {
    return this.contentOf(draft) !== this.contentOf(start);
  }

  private partsOf(draft: OperationDraft): readonly ExpensePart[] {
    if (!draft.several) {
      const [first] = draft.parts;
      return [this.savedPart({ ...first, name: '', amount: draft.amount })];
    }
    return draft.parts
      .filter((part) => this.isUsed(part, draft))
      .map((part) => this.savedPart(part));
  }

  private savedPart(part: PartDraft): ExpensePart {
    return {
      kindId: part.kindId,
      name: part.name.trim(),
      purpose: part.purpose || 'MUST',
      amount: this.moneyService.centsOf(part.amount) ?? 0,
    };
  }

  private contentOf(draft: OperationDraft): string {
    const parts = draft.parts.map((part) => ({ ...part, id: '' }));
    return JSON.stringify({ ...draft, parts });
  }

  private targetError(draft: OperationDraft): string | undefined {
    if (!this.needsAccountTo(draft)) {
      return undefined;
    }
    if (!draft.toId) {
      return 'finance.error.account';
    }
    const sameAccount = draft.type === 'TRANSFER' && draft.fromId === draft.toId;
    return sameAccount ? 'finance.error.sameAccount' : undefined;
  }

  private partsError(draft: OperationDraft): string | undefined {
    const used = draft.parts.filter((part) => this.isUsed(part, draft));
    const complete = used.every(
      (part) => part.kindId && part.purpose && this.moneyService.centsOf(part.amount),
    );
    return used.length > 0 && complete ? undefined : 'finance.error.parts';
  }
}
