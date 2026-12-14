import { Injectable, computed, inject } from '@angular/core';
import { ExpenseTemplate } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { ExpenseTextService } from './expense-text.service';

const MAX_SUGGESTIONS = 5;

@Injectable({ providedIn: 'root' })
export class TemplateSearchService {
  private readonly financeService = inject(FinanceService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly expenseTextService = inject(ExpenseTextService);

  private readonly uses = computed(() => {
    const uses = new Map<string, number>();
    this.financeService.operations().forEach((operation) => {
      const title = this.keyOf(operation.title || operation.parts[0]?.name || '');
      uses.set(title, (uses.get(title) ?? 0) + 1);
    });
    return uses;
  });

  readonly mostUsed = computed<readonly ExpenseTemplate[]>(() =>
    [...this.financePlanService.expenseTemplates()].sort(
      (first, second) =>
        this.usesOf(second) - this.usesOf(first) || first.title.localeCompare(second.title),
    ),
  );

  matching(text: string): readonly ExpenseTemplate[] {
    const written = this.expenseTextService.describingWordsOf(text);
    if (!written.length) {
      return [];
    }
    const matches = this.mostUsed().filter((template) => this.matches(template, written));
    const byTitle = matches.filter((template) => this.keyOf(template.title).startsWith(written[0]));
    const others = matches.filter((template) => !byTitle.includes(template));
    return [...byTitle, ...others].slice(0, MAX_SUGGESTIONS);
  }

  private matches(template: ExpenseTemplate, written: readonly string[]): boolean {
    const kind = this.financeService.kindOf(template.kindId)?.name ?? '';
    const known = this.expenseTextService.plainWordsOf(
      `${template.title} ${template.shop} ${kind}`,
    );
    return written.every((word) => known.some((knownWord) => knownWord.startsWith(word)));
  }

  private usesOf(template: ExpenseTemplate): number {
    return this.uses().get(this.keyOf(template.title)) ?? 0;
  }

  private keyOf(title: string): string {
    return this.expenseTextService.plainWordsOf(title).join(' ');
  }
}
