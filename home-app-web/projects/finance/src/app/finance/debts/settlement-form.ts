import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { DateField, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OperationType } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { AccountSelect } from '../dialog/account-select';
import { AmountField } from '../dialog/amount-field';
import { ExpenseExtras } from '../dialog/expense-extras';
import { ExpenseFields } from '../dialog/expense-fields';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import {
  DraftErrors,
  OperationDraft,
  OperationDraftService,
} from '../dialog/operation-draft.service';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { DebtService } from './debt.service';
import { SettlementDraftService } from './settlement-draft.service';

@Component({
  selector: 'app-settlement-form',
  imports: [
    AccountSelect,
    AmountField,
    DateField,
    ExpenseExtras,
    ExpenseFields,
    FinanceModal,
    TranslocoDirective,
  ],
  templateUrl: './settlement-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SettlementForm implements OnInit {
  private readonly financeService = inject(FinanceService);
  private readonly debtService = inject(DebtService);
  private readonly settlementDraftService = inject(SettlementDraftService);
  protected readonly operationDraftService = inject(OperationDraftService);
  protected readonly moneyService = inject(MoneyService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly debtId = input.required<string>();
  readonly settlementId = input<string | null>(null);
  private readonly newSettlementId = crypto.randomUUID();

  protected readonly debt = computed(() =>
    this.debtService.withoutSettlement(this.debtId(), this.settlementId()),
  );
  protected readonly draft = signal<OperationDraft>(this.operationDraftService.empty('EXPENSE'));
  private readonly start = signal<OperationDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly types = computed(() => {
    const loan = this.debt()?.loan;
    return loan ? this.settlementDraftService.typesOf(loan) : [];
  });
  protected readonly converting = computed(() => {
    const debt = this.debt();
    return !!debt && this.settlementDraftService.isConversion(debt, this.draft());
  });
  protected readonly placeOfLoan = computed(() => {
    const loan = this.debt()?.loan;
    const account = this.financeService.accountOf(loan?.fromId ?? null);
    return loan ? `${this.localFormatService.longDate(loan.date)} · ${account?.name}` : '';
  });
  private readonly allErrors = computed<DraftErrors>(() => {
    const debt = this.debt();
    return debt ? this.settlementDraftService.errors(debt, this.draft()) : {};
  });
  protected readonly errors = computed<DraftErrors>(() =>
    this.submitted() ? this.allErrors() : {},
  );
  protected readonly errorParams = computed(() => ({
    left: this.moneyService.text(this.debt()?.left ?? 0),
  }));
  protected readonly changed = computed(() =>
    this.operationDraftService.changed(this.draft(), this.start()),
  );

  ngOnInit(): void {
    const debt = this.debt();
    if (!debt) {
      return;
    }
    const edited = this.financeService.operationOf(this.settlementId() ?? '');
    const draft = edited
      ? this.settlementDraftService.of(debt.loan, edited)
      : this.settlementDraftService.empty(debt);
    this.draft.set(draft);
    this.start.set(draft);
  }

  protected changeType(type: OperationType): void {
    this.change({ type });
    this.submitted.set(false);
  }

  protected change(change: Partial<OperationDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const debt = this.debt();
    if (!debt || Object.keys(this.allErrors()).length > 0) {
      return;
    }
    const id = this.settlementId() ?? this.newSettlementId;
    const settlement = this.settlementDraftService.operation(debt, this.draft(), id);
    const saving = this.financeService.saveOperation(settlement);
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }
}
