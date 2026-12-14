import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { DebtService } from '../debts/debt.service';
import { OperationRemovalService } from '../operations/operation-removal.service';
import { OperationTextService } from '../operations/operation-text.service';
import { RefundService } from '../refunds/refund.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceModal } from '../shared/finance-modal';
import { MoneyService } from '../shared/money.service';
import { FinanceDialogService } from './finance-dialog.service';

@Component({
  selector: 'app-operation-details',
  imports: [AppIcon, FinanceIcon, FinanceModal, TranslocoDirective],
  templateUrl: './operation-details.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OperationDetails {
  protected readonly financeService = inject(FinanceService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly moneyService = inject(MoneyService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly operationRemovalService = inject(OperationRemovalService);
  protected readonly operationTextService = inject(OperationTextService);
  private readonly debtService = inject(DebtService);
  private readonly refundService = inject(RefundService);

  readonly operationId = input.required<string>();
  protected readonly operation = computed(() =>
    this.financeService.operationOf(this.operationId()),
  );
  protected readonly from = computed(() =>
    this.financeService.accountOf(this.operation()?.fromId ?? null),
  );
  protected readonly to = computed(() =>
    this.financeService.accountOf(this.operation()?.toId ?? null),
  );
  protected readonly heading = computed(() => {
    const operation = this.operation();
    return operation ? this.operationTextService.titleOf(operation) : '';
  });
  protected readonly loan = computed(
    () => this.debtService.debtOf(this.operation()?.debtId ?? null)?.loan,
  );

  protected readonly bought = computed(() =>
    this.financeService.operationOf(this.operation()?.expenseId ?? ''),
  );
  protected readonly refunds = computed(() => this.refundService.refundsOf(this.operationId()));
  protected readonly refundable = computed(() => {
    const operation = this.operation();
    return !!operation && this.refundService.refundableItems(operation, null).length > 0;
  });

  protected readonly repeatable = computed(() => {
    const operation = this.operation();
    return operation?.type === 'EXPENSE' && !operation.debtId && operation.parts.length === 1;
  });

  protected accountNameOf(refund: Operation): string {
    return this.financeService.accountOf(refund.toId)?.name ?? '';
  }

  protected edit(edited: Operation): void {
    if (edited.expenseId) {
      this.financeDialogService.editRefund(edited.expenseId, edited.id);
      return;
    }
    if (edited.debtId) {
      this.financeDialogService.editSettlement(edited.debtId, edited.id);
      return;
    }
    this.financeDialogService.editOperation(edited.id);
  }
}
