import { ChangeDetectionStrategy, Component, DOCUMENT, computed, inject } from '@angular/core';
import { takeUntilDestroyed, toSignal } from '@angular/core/rxjs-interop';
import { EventType, Router, RouterOutlet } from '@angular/router';
import { AppIcon, PhonesService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { interval } from 'rxjs';
import { filter, map } from 'rxjs/operators';
import { AccountForm } from './accounts/account-form';
import { DepositEnd } from './accounts/deposit-end';
import { FinanceBackupService } from './backup/finance-backup.service';
import { FinancePlanService } from './data/finance-plan.service';
import { FinanceService } from './data/finance.service';
import { AssignmentForm } from './summary/assignment-form';
import { DebtDetails } from './debts/debt-details';
import { DebtService } from './debts/debt.service';
import { SettlementForm } from './debts/settlement-form';
import { FinanceDialogService } from './dialog/finance-dialog.service';
import { OperationDetails } from './dialog/operation-details';
import { OperationForm } from './dialog/operation-form';
import { GoalDetails } from './goals/goal-details';
import { GoalEntryForm } from './goals/goal-entry-form';
import { GoalForm } from './goals/goal-form';
import { HeroKindsForm } from './kinds/hero-kinds-form';
import { KindForm } from './kinds/kind-form';
import { LimitsForm } from './limits/limits-form';
import { RecurringMonthForm } from './recurring/recurring-month-form';
import { RecurringOperationForm } from './recurring/recurring-operation-form';
import { RefundForm } from './refunds/refund-form';
import { PhoneExpenseService } from './phone/phone-expense.service';
import { QuickEntryService } from './quick/quick-entry.service';
import { ExpenseTemplateForm } from './templates/expense-template-form';
import { OperationFiltersService } from './operations/operation-filters.service';

const OTHER_PAGES = [
  '/accounts',
  '/kinds',
  '/summary',
  '/debts',
  '/recurring',
  '/templates',
  '/goals',
  '/purchases',
  '/to-check',
  '/settings',
];

const PHONE_CHECK_MILLIS = 10_000;

@Component({
  selector: 'app-finance-layout',
  imports: [
    AccountForm,
    AppIcon,
    AssignmentForm,
    DebtDetails,
    DepositEnd,
    ExpenseTemplateForm,
    GoalDetails,
    GoalEntryForm,
    GoalForm,
    HeroKindsForm,
    KindForm,
    LimitsForm,
    OperationDetails,
    OperationForm,
    RecurringMonthForm,
    RecurringOperationForm,
    RefundForm,
    RouterOutlet,
    SettlementForm,
    TranslocoDirective,
  ],
  templateUrl: './finance-layout.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  host: {
    '(window:beforeunload)': 'warnBeforeUnload($event)',
    '(window:focus)': 'phoneExpenseService.check()',
    '(document:visibilitychange)': 'checkWhenShown()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FinanceLayout {
  protected readonly financeService = inject(FinanceService);
  protected readonly financePlanService = inject(FinancePlanService);
  protected readonly debtService = inject(DebtService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly operationFiltersService = inject(OperationFiltersService);
  protected readonly financeBackupService = inject(FinanceBackupService);
  protected readonly phoneExpenseService = inject(PhoneExpenseService);
  private readonly phonesService = inject(PhonesService);
  private readonly quickEntryService = inject(QuickEntryService);
  private readonly router = inject(Router);
  private readonly document = inject(DOCUMENT);

  private readonly url = toSignal(
    this.router.events.pipe(
      filter((event) => event.type === EventType.NavigationEnd),
      map(() => this.router.url),
    ),
    { initialValue: this.router.url },
  );
  protected readonly onAccountsPage = computed(() => this.url().startsWith('/accounts'));
  protected readonly onKindsPage = computed(() => this.url().startsWith('/kinds'));
  protected readonly onSummaryPage = computed(() => this.url().startsWith('/summary'));
  protected readonly onDebtsPage = computed(() => this.url().startsWith('/debts'));
  protected readonly onRecurringPage = computed(() => this.url().startsWith('/recurring'));
  protected readonly onTemplatesPage = computed(() => this.url().startsWith('/templates'));
  protected readonly onPurchasesPage = computed(() => this.url().startsWith('/purchases'));
  protected readonly onGoalsPage = computed(() => this.url().startsWith('/goals'));
  protected readonly onToCheckPage = computed(() => this.url().startsWith('/to-check'));
  protected readonly toCheckCount = computed(
    () =>
      this.phoneExpenseService.waiting().length + this.financePlanService.waitingMonths().length,
  );
  protected readonly toCheckShown = computed(
    () => this.phonesService.available() || this.toCheckCount() > 0,
  );
  protected readonly recurringCount = computed(
    () =>
      this.financePlanService.recurringExpenses().length +
      this.financePlanService.recurringIncomes().length,
  );
  protected readonly onOperationsPage = computed(
    () => !OTHER_PAGES.some((address) => this.url().startsWith(address)),
  );

  protected readonly accountCount = computed(
    () => this.financeService.bankAccounts().filter((account) => !account.archived).length,
  );

  constructor() {
    this.financeService.load();
    this.phoneExpenseService.check();
    interval(PHONE_CHECK_MILLIS)
      .pipe(
        filter(() => this.document.visibilityState === 'visible'),
        takeUntilDestroyed(),
      )
      .subscribe(() => this.phoneExpenseService.check());
  }

  protected checkWhenShown(): void {
    if (this.document.visibilityState === 'visible') {
      this.phoneExpenseService.check();
    }
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.quickEntryService.changed()) {
      event.preventDefault();
    }
  }

  protected openOperations(): void {
    this.operationFiltersService.shelf.set('ALL');
    this.open('/');
  }

  protected restoreBackup(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    input.value = '';
    if (file) {
      this.financeBackupService.restore(file);
    }
  }

  protected open(address: string): void {
    void this.router.navigateByUrl(address);
  }
}
