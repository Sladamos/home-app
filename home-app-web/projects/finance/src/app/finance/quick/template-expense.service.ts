import { Injectable, inject } from '@angular/core';
import { ExpenseTemplate } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { MoneyService } from '../shared/money.service';
import { UnderstoodExpense } from './expense-text.service';

@Injectable({ providedIn: 'root' })
export class TemplateExpenseService {
  private readonly financeService = inject(FinanceService);
  private readonly moneyService = inject(MoneyService);

  expenseOn(date: string, template: ExpenseTemplate): UnderstoodExpense {
    const { title, shop, purpose } = template;
    const account = this.financeService
      .activeAccounts()
      .find(({ id }) => id === template.accountId);
    const kind = this.financeService.activeKinds().find(({ id }) => id === template.kindId);
    return {
      title,
      shop,
      date,
      amount: this.moneyService.fieldText(template.amount),
      fromId: account?.id ?? '',
      kindId: kind?.id ?? '',
      purpose: kind ? purpose : '',
    };
  }
}
