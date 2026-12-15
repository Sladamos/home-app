import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { Router } from '@angular/router';
import { AppIcon, LocalFormatService, PhonesService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { WaitingMonth } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { OperationTextService } from '../operations/operation-text.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { PhoneExpenseService } from './phone-expense.service';

@Component({
  selector: 'app-phone-expenses-page',
  imports: [AppIcon, FinanceIcon, TranslocoDirective],
  templateUrl: './phone-expenses-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PhoneExpensesPage {
  protected readonly phoneExpenseService = inject(PhoneExpenseService);
  protected readonly phonesService = inject(PhonesService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly financeSavingService = inject(FinanceSavingService);
  protected readonly moneyService = inject(MoneyService);
  private readonly router = inject(Router);
  private readonly operationTextService = inject(OperationTextService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly financeService = inject(FinanceService);
  private readonly toastService = inject(ToastService);

  protected readonly monthRows = computed(() =>
    this.financePlanService.waitingMonths().map((waitingMonth) => {
      const account = this.financeService.accountOf(waitingMonth.accountId)?.name ?? '';
      const date = this.localFormatService.longDate(waitingMonth.date);
      const kindId = this.financePlanService.recurringExpenseOf(waitingMonth.id)?.kindId ?? '';
      const kindIcon = this.financeService.kindOf(kindId)?.icon ?? 'bag';
      return {
        ...waitingMonth,
        details: [date, account].filter(Boolean).join(' · '),
        icon: waitingMonth.type === 'INCOME' ? 'cash' : kindIcon,
      };
    }),
  );

  protected readonly rows = computed(() =>
    this.phoneExpenseService.waiting().map((phoneExpense) => {
      const { operation } = phoneExpense;
      const [part] = operation.parts;
      const date = this.localFormatService.longDate(operation.date);
      const details = this.operationTextService.detailsOf(operation);
      return {
        ...phoneExpense,
        title: this.operationTextService.titleOf(operation),
        details: [date, details].filter(Boolean).join(' · '),
        icon: this.operationTextService.iconOf(operation),
        purpose: part.kindId ? part.purpose : '',
        amount: operation.amount,
      };
    }),
  );

  constructor() {
    this.phonesService.load();
    this.phoneExpenseService.check();
  }

  protected book(waitingMonth: WaitingMonth): void {
    const { date, amount } = waitingMonth;
    const booking = this.financeService.bookMonth(waitingMonth, { date, amount });
    this.financeSavingService.save(booking, () =>
      this.toastService.show({ messageKey: 'finance.toast.saved' }),
    );
  }

  protected skip(waitingMonth: WaitingMonth): void {
    const skipping = this.financeService.skipMonth(waitingMonth);
    this.financeSavingService.save(skipping, () =>
      this.toastService.show({
        messageKey: 'finance.recurring.skipped',
        params: { name: waitingMonth.title },
      }),
    );
  }

  protected openPhones(): void {
    void this.router.navigateByUrl('/settings');
  }
}
