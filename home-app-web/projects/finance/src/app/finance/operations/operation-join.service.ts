import { Injectable, inject } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { concat } from 'rxjs';
import { last } from 'rxjs/operators';
import { Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { RefundService } from '../refunds/refund.service';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { OperationTextService } from './operation-text.service';

@Injectable({ providedIn: 'root' })
export class OperationJoinService {
  private readonly financeService = inject(FinanceService);
  private readonly financeSavingService = inject(FinanceSavingService);
  private readonly operationTextService = inject(OperationTextService);
  private readonly refundService = inject(RefundService);
  private readonly toastService = inject(ToastService);

  canMove(operation: Operation): boolean {
    const ordinaryExpense = operation.type === 'EXPENSE' && !operation.debtId;
    return ordinaryExpense && this.refundService.refundsOf(operation.id).length === 0;
  }

  canJoin(joined: Operation, kept: Operation): boolean {
    const sameDayAndAccount = joined.date === kept.date && joined.fromId === kept.fromId;
    const keptIsExpense = kept.type === 'EXPENSE' && !kept.debtId;
    return joined.id !== kept.id && this.canMove(joined) && keptIsExpense && sameDayAndAccount;
  }

  join(joined: Operation, kept: Operation): void {
    if (!this.canJoin(joined, kept)) {
      return;
    }
    const title = this.operationTextService.titleOf(kept);
    const joining = this.financeService.joinOperations(kept.id, joined.id);
    this.financeSavingService.save(joining, () =>
      this.toastService.show({
        messageKey: 'finance.toast.joined',
        params: { title },
        undo: () => this.split(kept, joined),
      }),
    );
  }

  private split(kept: Operation, joined: Operation): void {
    const saving = concat(
      this.financeService.saveOperation(kept),
      this.financeService.saveOperation(joined),
    ).pipe(last());
    this.financeSavingService.save(saving, () => undefined);
  }
}
