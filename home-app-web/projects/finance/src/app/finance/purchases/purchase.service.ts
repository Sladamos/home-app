import { Injectable, computed, inject } from '@angular/core';
import { ExpenseKind, ExpensePart, Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { RefundService } from '../refunds/refund.service';

export interface Purchase {
  readonly id: string;
  readonly expense: Operation;
  readonly kind: ExpenseKind | undefined;
  readonly name: string;
  readonly paid: number;
  readonly refunded: number;
}

export interface PurchaseSums {
  readonly count: number;
  readonly spent: number;
  readonly latest: string;
  readonly cheapest: number;
  readonly dearest: number;
}

@Injectable({ providedIn: 'root' })
export class PurchaseService {
  private readonly financeService = inject(FinanceService);
  private readonly refundService = inject(RefundService);

  private readonly refundedParts = computed(() => {
    const parts = new Map<string, readonly ExpensePart[]>();
    for (const { expenseId, parts: returned } of this.financeService.operations()) {
      if (expenseId) {
        parts.set(expenseId, [...(parts.get(expenseId) ?? []), ...returned]);
      }
    }
    return parts;
  });
  private readonly searchable = computed(() =>
    this.financeService
      .operations()
      .filter((operation) => operation.type === 'EXPENSE')
      .flatMap((expense) => this.purchasesOf(expense))
      .map((purchase) => ({ purchase, text: this.textOf(purchase) })),
  );

  matching(searched: string): readonly Purchase[] {
    const words = this.plain(searched).split(/\s+/).filter(Boolean);
    return this.searchable()
      .filter(({ text }) => words.every((word) => text.includes(word)))
      .map(({ purchase }) => purchase);
  }

  sumsOf(purchases: readonly Purchase[]): PurchaseSums {
    const prices = purchases.map(({ paid }) => paid);
    return {
      count: purchases.length,
      spent: purchases.reduce((sum, { paid, refunded }) => sum + paid - refunded, 0),
      latest: purchases.reduce(
        (latest, { expense: { date } }) => (date > latest ? date : latest),
        '',
      ),
      cheapest: Math.min(...prices),
      dearest: Math.max(...prices),
    };
  }

  private purchasesOf(expense: Operation): readonly Purchase[] {
    const refunded = this.refundedParts().get(expense.id) ?? [];
    const parts = new Map(expense.parts.map((part) => [this.refundService.keyOf(part), part]));
    return [...parts].map(([key, part]) => {
      const kind = this.financeService.kindOf(part.kindId);
      const onlyPart = parts.size === 1 ? expense.title : '';
      return {
        id: `${expense.id}/${key}`,
        expense,
        kind,
        name: part.name || onlyPart || (kind?.name ?? ''),
        paid: this.refundService.amountOf(expense.parts, key),
        refunded: this.refundService.amountOf(refunded, key),
      };
    });
  }

  private textOf({ name, kind, expense }: Purchase): string {
    const texts = [name, kind?.name ?? '', expense.title, expense.shop, expense.description];
    return this.plain(texts.join(' '));
  }

  private plain(text: string): string {
    return text
      .normalize('NFKD')
      .replace(/\p{Diacritic}/gu, '')
      .toLowerCase()
      .replaceAll('ł', 'l');
  }
}
