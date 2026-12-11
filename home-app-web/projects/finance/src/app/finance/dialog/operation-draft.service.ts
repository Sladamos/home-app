import { Injectable, inject } from '@angular/core';
import { ClockService } from '@home-app/shell';
import {
  ExpenseMarker,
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
  readonly purpose: ExpensePurpose;
  readonly amount: string;
}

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
  readonly parts: readonly PartDraft[];
}

export interface DraftErrors {
  readonly amount?: string;
  readonly title?: string;
  readonly from?: string;
  readonly to?: string;
  readonly parts?: string;
}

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
      fromId: type === 'INCOME' ? '' : mainId,
      toId: type === 'INCOME' ? mainId : '',
      purpose: 'UNKNOWN',
      source: 'SALARY',
      shop: '',
      markers: [],
      parts: [this.emptyPart()],
    };
  }

  emptyPart(): PartDraft {
    const [kind] = this.financeService.activeKinds();
    return {
      id: crypto.randomUUID(),
      kindId: kind?.id ?? '',
      name: '',
      purpose: kind?.purpose ?? 'MUST',
      amount: '',
    };
  }

  of(operation: Operation): OperationDraft {
    const single = operation.parts.length === 1;
    return {
      type: operation.type,
      amount: this.moneyService.fieldText(operation.amount),
      date: operation.date,
      title: operation.title,
      description: operation.description,
      fromId: operation.fromId ?? '',
      toId: operation.toId ?? '',
      purpose: operation.purpose,
      source: operation.source,
      shop: operation.shop,
      markers: operation.markers,
      parts: operation.parts.map((part) => ({
        ...part,
        id: crypto.randomUUID(),
        amount: single ? '' : this.moneyService.fieldText(part.amount),
      })),
    };
  }

  restOf(draft: OperationDraft): number {
    const total = this.moneyService.centsOf(draft.amount) ?? 0;
    const given = draft.parts.map((part) => this.moneyService.centsOf(part.amount) ?? 0);
    return total - given.reduce((sum, amount) => sum + amount, 0);
  }

  restPartId(draft: OperationDraft): string | null {
    return draft.parts.find((part) => part.amount.trim() === '')?.id ?? null;
  }

  wrongPart(draft: OperationDraft, part: PartDraft): boolean {
    if (part.id === this.restPartId(draft)) {
      return this.restOf(draft) <= 0;
    }
    return !this.moneyService.centsOf(part.amount);
  }

  errors(draft: OperationDraft): DraftErrors {
    const needsFrom = draft.type !== 'INCOME';
    const needsTo = draft.type !== 'EXPENSE';
    const sameAccount = needsFrom && needsTo && draft.fromId === draft.toId;
    const errors = {
      amount: this.moneyService.centsOf(draft.amount) ? undefined : 'finance.error.amount',
      title: draft.type === 'TRANSFER' || draft.title.trim() ? undefined : 'finance.error.title',
      from: needsFrom && !draft.fromId ? 'finance.error.account' : undefined,
      to: this.targetError(needsTo && !draft.toId, sameAccount),
      parts: draft.type === 'EXPENSE' ? this.partsError(draft) : undefined,
    };
    return Object.fromEntries(Object.entries(errors).filter(([, error]) => error));
  }

  operation(draft: OperationDraft, id: string): Operation {
    const expense = draft.type === 'EXPENSE';
    const restPartId = this.restPartId(draft);
    const rest = this.restOf(draft);
    const parts = draft.parts.map((part) => ({
      kindId: part.kindId,
      name: part.name.trim(),
      purpose: part.purpose,
      amount: part.id === restPartId ? rest : (this.moneyService.centsOf(part.amount) ?? 0),
    }));
    return {
      id,
      type: draft.type,
      date: draft.date,
      title: draft.title.trim(),
      description: draft.description.trim(),
      amount: this.moneyService.centsOf(draft.amount) ?? 0,
      fromId: draft.type === 'INCOME' ? null : draft.fromId,
      toId: expense ? null : draft.toId,
      purpose: draft.purpose,
      source: draft.source,
      shop: expense ? draft.shop.trim() : '',
      markers: expense ? draft.markers : [],
      parts: expense ? parts : [],
    };
  }

  changed(draft: OperationDraft, start: OperationDraft): boolean {
    return this.contentOf(draft) !== this.contentOf(start);
  }

  private contentOf(draft: OperationDraft): string {
    const parts = draft.parts.map((part) => ({ ...part, id: '' }));
    return JSON.stringify({ ...draft, parts });
  }

  private targetError(missing: boolean, sameAccount: boolean): string | undefined {
    if (missing) {
      return 'finance.error.account';
    }
    return sameAccount ? 'finance.error.sameAccount' : undefined;
  }

  private partsError(draft: OperationDraft): string | undefined {
    if (!this.moneyService.centsOf(draft.amount)) {
      return undefined;
    }
    const rest = this.restOf(draft);
    const restPartId = this.restPartId(draft);
    if (rest < 0) {
      return 'finance.error.partsTooMuch';
    }
    if (restPartId && rest === 0) {
      return 'finance.error.partsFull';
    }
    if (draft.parts.some((part) => this.wrongPart(draft, part))) {
      return 'finance.error.partAmount';
    }
    return !restPartId && rest > 0 ? 'finance.error.partsTooLittle' : undefined;
  }
}
