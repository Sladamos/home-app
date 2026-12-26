import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { AppIcon, ConfirmService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { OperationRemovalService } from '../operations/operation-removal.service';
import { OperationTextService } from '../operations/operation-text.service';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { Debt, DebtService } from './debt.service';

@Component({
  selector: 'app-debt-details',
  imports: [AppIcon, FinanceModal, TranslocoDirective],
  templateUrl: './debt-details.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DebtDetails {
  private readonly financeService = inject(FinanceService);
  private readonly debtService = inject(DebtService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly moneyService = inject(MoneyService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly operationTextService = inject(OperationTextService);
  private readonly operationRemovalService = inject(OperationRemovalService);
  private readonly financeSavingService = inject(FinanceSavingService);
  private readonly confirmService = inject(ConfirmService);

  readonly debtId = input.required<string>();
  protected readonly debt = computed(() => this.debtService.debtOf(this.debtId()));
  protected readonly heading = computed(() => {
    const loan = this.debt()?.loan;
    return [loan?.person, loan?.title].filter(Boolean).join(' · ');
  });

  protected boughtOf(
    loan: Operation,
  ): readonly { readonly name: string; readonly amount: number }[] {
    return loan.parts.map((part) => ({
      name: part.name || loan.title || (this.financeService.kindOf(part.kindId)?.name ?? ''),
      amount: part.amount,
    }));
  }

  protected accountNameOf(operation: Operation): string {
    return this.financeService.accountOf(operation.fromId ?? operation.toId)?.name ?? '';
  }

  protected openSettlement(settlement: Operation): void {
    if (settlement.type === 'EXPENSE') {
      this.financeDialogService.openOperation(settlement.id);
      return;
    }
    this.financeDialogService.editSettlement(this.debtId(), settlement.id);
  }

  protected removeSettlement(settlement: Operation): void {
    const removing = this.financeService.removeOperation(settlement.id);
    this.confirmService.ask({
      titleKey: 'finance.debt.removeSettlementTitle',
      textKey: 'finance.debt.removeSettlementText',
      cancelKey: 'app.cancel',
      confirmKey: 'finance.remove',
      danger: true,
      onConfirm: () => this.financeSavingService.save(removing, () => undefined),
    });
  }

  protected remove({ loan, settlements }: Debt): void {
    if (settlements.length === 0) {
      this.operationRemovalService.remove(loan);
      return;
    }
    const removing = this.financeService.removeOperation(loan.id);
    this.confirmService.ask({
      titleKey: 'finance.debt.removeTitle',
      textKey: 'finance.debt.removeText',
      cancelKey: 'app.cancel',
      confirmKey: 'finance.remove',
      danger: true,
      onConfirm: () =>
        this.financeSavingService.save(removing, () => this.financeDialogService.close()),
    });
  }
}
