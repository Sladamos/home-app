import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { EventType, Router, RouterOutlet } from '@angular/router';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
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
import { RecurringExpenseForm } from './recurring/recurring-expense-form';
import { RefundForm } from './refunds/refund-form';
import { OperationFiltersService, OperationShelf } from './operations/operation-filters.service';

const OTHER_PAGES = [
  '/accounts',
  '/kinds',
  '/summary',
  '/debts',
  '/recurring',
  '/goals',
  '/purchases',
];

@Component({
  selector: 'app-finance-layout',
  imports: [
    AccountForm,
    AppIcon,
    AssignmentForm,
    DebtDetails,
    DepositEnd,
    GoalDetails,
    GoalEntryForm,
    GoalForm,
    HeroKindsForm,
    KindForm,
    LimitsForm,
    OperationDetails,
    OperationForm,
    RecurringExpenseForm,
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
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FinanceLayout {
  protected readonly financeService = inject(FinanceService);
  protected readonly financePlanService = inject(FinancePlanService);
  protected readonly debtService = inject(DebtService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly operationFiltersService = inject(OperationFiltersService);
  protected readonly financeBackupService = inject(FinanceBackupService);
  private readonly router = inject(Router);

  protected readonly shelves: readonly OperationShelf[] = ['ALL', 'EXPENSE', 'INCOME', 'TRANSFER'];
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
  protected readonly onPurchasesPage = computed(() => this.url().startsWith('/purchases'));
  protected readonly onGoalsPage = computed(() => this.url().startsWith('/goals'));
  protected readonly onOperationsPage = computed(
    () => !OTHER_PAGES.some((address) => this.url().startsWith(address)),
  );

  protected readonly accountCount = computed(
    () => this.financeService.bankAccounts().filter((account) => !account.archived).length,
  );

  constructor() {
    this.financeService.load();
  }

  protected openShelf(shelf: OperationShelf): void {
    this.operationFiltersService.shelf.set(shelf);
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
