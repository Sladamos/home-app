import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Account } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';

@Component({
  selector: 'app-accounts-page',
  imports: [AppIcon, FinanceIcon, TranslocoDirective],
  templateUrl: './accounts-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AccountsPage {
  protected readonly financeService = inject(FinanceService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  private readonly financeSavingService = inject(FinanceSavingService);

  protected readonly moneyService = inject(MoneyService);

  protected readonly groups = computed(() => {
    const accounts = this.financeService.bankAccounts().filter((account) => !account.archived);
    return [
      {
        key: 'everyday',
        accounts: accounts.filter((account) => this.financeService.isEveryday(account)),
      },
      {
        key: 'savings',
        accounts: accounts.filter((account) => !this.financeService.isEveryday(account)),
      },
    ];
  });
  protected readonly archived = computed(() =>
    this.financeService.bankAccounts().filter((account) => account.archived),
  );

  protected restore(account: Account): void {
    const restoring = this.financeService.saveAccount({ ...account, archived: false });
    this.financeSavingService.save(restoring, () => undefined);
  }
}
