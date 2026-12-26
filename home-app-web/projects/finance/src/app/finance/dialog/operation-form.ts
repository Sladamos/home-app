import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import {
  INCOME_SOURCES,
  IncomeSource,
  LOAN_TYPES,
  LoanType,
  OperationType,
  PURPOSES,
} from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { DebtService } from '../debts/debt.service';
import { PhoneExpenseService } from '../phone/phone-expense.service';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { PurposeChips } from '../shared/purpose-chips';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { AccountSelect } from './account-select';
import { AmountField } from './amount-field';
import { ExpenseExtras } from './expense-extras';
import { ExpenseFields } from './expense-fields';
import { FinanceDialogService } from './finance-dialog.service';
import { DraftErrors, OperationDraft, OperationDraftService } from './operation-draft.service';

type TextField = 'title' | 'description' | 'person';

@Component({
  selector: 'app-operation-form',
  imports: [
    A11yModule,
    AccountSelect,
    AmountField,
    DateField,
    ExpenseExtras,
    ExpenseFields,
    FinanceModal,
    PurposeChips,
    TranslocoDirective,
  ],
  templateUrl: './operation-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OperationForm implements OnInit {
  private readonly financeService = inject(FinanceService);
  protected readonly debtService = inject(DebtService);
  private readonly moneyService = inject(MoneyService);
  protected readonly operationDraftService = inject(OperationDraftService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly phoneExpenseService = inject(PhoneExpenseService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly operationId = input<string | null>(null);
  readonly phoneExpenseId = input<string | null>(null);
  readonly startType = input<OperationType>('EXPENSE');
  private readonly newOperationId = crypto.randomUUID();

  protected readonly types: readonly OperationType[] = ['EXPENSE', 'INCOME', 'TRANSFER'];
  protected readonly loanTypes = LOAN_TYPES;
  protected readonly purposes = PURPOSES;
  protected readonly sources = INCOME_SOURCES;

  protected readonly draft = signal<OperationDraft>(this.operationDraftService.empty('EXPENSE'));
  private readonly start = signal<OperationDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly isLoan = computed(() => this.debtService.isLoan(this.draft().type));
  protected readonly isPurchase = computed(() =>
    this.operationDraftService.isPurchase(this.draft()),
  );
  protected readonly headingKey = computed(() => {
    if (!this.operationId()) {
      return 'finance.form.new';
    }
    return this.isLoan() ? 'finance.debt.edit' : 'finance.form.edit';
  });
  private readonly settled = computed(
    () => this.debtService.debtOf(this.operationId())?.settled ?? 0,
  );
  protected readonly errorParams = computed(() => ({
    settled: this.moneyService.text(this.settled()),
  }));
  private readonly allErrors = computed<DraftErrors>(() => {
    const errors = this.operationDraftService.errors(this.draft());
    const total = this.operationDraftService.totalOf(this.draft());
    return !errors.amount && total < this.settled()
      ? { ...errors, amount: 'finance.error.alreadySettled' }
      : errors;
  });
  protected readonly errors = computed<DraftErrors>(() =>
    this.submitted() ? this.allErrors() : {},
  );
  protected readonly changed = computed(() =>
    this.operationDraftService.changed(this.draft(), this.start()),
  );

  ngOnInit(): void {
    const edited = this.financeService.operationOf(this.operationId() ?? '');
    const written = this.phoneExpenseService.waitingOf(this.phoneExpenseId());
    const empty = this.operationDraftService.empty(this.startType());
    const draft = edited ? this.operationDraftService.of(edited) : (written?.draft ?? empty);
    this.draft.set(draft);
    this.start.set(draft);
  }

  protected changeType(type: OperationType): void {
    const clean = this.operationDraftService.empty(type);
    const { fromId, toId } = clean;
    this.start.set(clean);
    this.change({ type, fromId, toId });
    this.submitted.set(false);
  }

  protected changeLoanType(type: LoanType): void {
    const accountId = this.draft().fromId || this.draft().toId;
    const wasLoan = this.isLoan();
    this.changeType(type);
    if (wasLoan) {
      this.change(type === 'LENT' ? { fromId: accountId } : { toId: accountId });
    }
  }

  protected changeText(field: TextField, event: Event): void {
    this.change({ [field]: (event.target as HTMLInputElement).value });
  }

  protected change(change: Partial<OperationDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeSource(event: Event): void {
    this.change({ source: (event.target as HTMLSelectElement).value as IncomeSource });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.allErrors()).length > 0) {
      return;
    }
    const id = this.operationId() ?? this.phoneExpenseId() ?? this.newOperationId;
    const operation = this.operationDraftService.operation(this.draft(), id);
    const saving = this.financeService.saveOperation(operation);
    this.financeSavingService.save(saving, () => {
      this.phoneExpenseService.forget(id);
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }
}
