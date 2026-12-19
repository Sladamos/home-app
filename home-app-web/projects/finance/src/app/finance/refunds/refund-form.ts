import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { ClockService, DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Operation } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { AccountSelect } from '../dialog/account-select';
import { AmountField } from '../dialog/amount-field';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { OperationDraftService } from '../dialog/operation-draft.service';
import { OperationTextService } from '../operations/operation-text.service';
import { FinanceIcon } from '../shared/finance-icon';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { RefundService, RefundableItem } from './refund.service';
import { AmountSum } from '../shared/amount-sum';

interface RefundDraft {
  readonly toId: string;
  readonly date: string;
  readonly amounts: Readonly<Record<string, string>>;
}

@Component({
  selector: 'app-refund-form',
  imports: [
    AmountSum,
    AccountSelect,
    AmountField,
    DateField,
    FinanceIcon,
    FinanceModal,
    TranslocoDirective,
  ],
  templateUrl: './refund-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RefundForm implements OnInit {
  protected readonly financeService = inject(FinanceService);
  private readonly refundService = inject(RefundService);
  private readonly operationDraftService = inject(OperationDraftService);
  private readonly operationTextService = inject(OperationTextService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  private readonly clockService = inject(ClockService);
  protected readonly moneyService = inject(MoneyService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly expenseId = input.required<string>();
  readonly refundId = input<string | null>(null);
  private readonly newRefundId = crypto.randomUUID();

  protected readonly expense = computed(() => this.financeService.operationOf(this.expenseId()));
  protected readonly title = computed(() => {
    const expense = this.expense();
    return expense ? this.operationTextService.titleOf(expense) : '';
  });
  protected readonly items = computed(() => {
    const expense = this.expense();
    return expense ? this.refundService.refundableItems(expense, this.refundId()) : [];
  });
  protected readonly draft = signal<RefundDraft>({ toId: '', date: '', amounts: {} });
  private readonly start = signal<RefundDraft>(this.draft());
  protected readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.start()),
  );
  protected readonly sum = computed(() =>
    this.items().reduce((sum, item) => sum + this.centsOf(item), 0),
  );
  protected readonly nothingChosen = computed(
    () => !this.items().some((item) => this.textOf(item).trim()),
  );
  protected readonly tooEarly = computed(() => this.draft().date < (this.expense()?.date ?? ''));
  private readonly wrong = computed(
    () =>
      this.nothingChosen() ||
      this.tooEarly() ||
      !this.draft().toId ||
      this.items().some((item) => this.errorOf(item)),
  );

  ngOnInit(): void {
    const edited = this.financeService.operationOf(this.refundId() ?? '');
    const items = this.items();
    const amounts = items.map((item) => {
      const amount = edited ? this.refundService.amountOf(edited.parts, item.key) : 0;
      const proposed = amount || (items.length === 1 ? item.left : 0);
      return [item.key, proposed ? this.moneyService.fieldText(proposed) : ''];
    });
    const draft: RefundDraft = {
      toId: edited?.toId ?? this.expense()?.fromId ?? '',
      date: edited?.date ?? this.clockService.today(),
      amounts: Object.fromEntries(amounts),
    };
    this.draft.set(draft);
    this.start.set(draft);
  }

  protected textOf({ key }: RefundableItem): string {
    return this.draft().amounts[key] ?? '';
  }

  protected errorOf(item: RefundableItem): string | undefined {
    if (!this.textOf(item).trim()) {
      return undefined;
    }
    const cents = this.centsOf(item);
    if (!cents) {
      return 'finance.error.amount';
    }
    return cents > item.left ? 'finance.error.debtLeft' : undefined;
  }

  protected leftOf({ left }: RefundableItem): Record<string, string> {
    return { left: this.moneyService.text(left) };
  }

  protected write(item: RefundableItem, text: string): void {
    const amounts = { ...this.draft().amounts, [item.key]: text };
    this.change({ amounts });
  }

  protected toggle(item: RefundableItem, event: Event): void {
    const { checked } = event.target as HTMLInputElement;
    this.write(item, checked ? this.moneyService.fieldText(item.left) : '');
  }

  protected writeFrom(item: RefundableItem, event: Event): void {
    this.write(item, (event.target as HTMLInputElement).value);
  }

  protected chooseAll(): void {
    const amounts = this.items().map(({ key, left }) => [key, this.moneyService.fieldText(left)]);
    this.change({ amounts: Object.fromEntries(amounts) });
  }

  protected change(change: Partial<RefundDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const expense = this.expense();
    if (!expense || this.wrong()) {
      return;
    }
    const refund = this.refundOf(expense);
    const saving = this.financeService.saveOperation(refund);
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }

  private refundOf(expense: Operation): Operation {
    const { toId, date } = this.draft();
    const empty = this.operationDraftService.empty('REFUND');
    const refund = this.operationDraftService.operation(
      { ...empty, toId, date },
      this.refundId() ?? this.newRefundId,
    );
    const parts = this.items()
      .map((item) => ({ ...item.part, amount: this.centsOf(item) }))
      .filter(({ amount }) => amount > 0);
    return { ...refund, parts, amount: this.sum(), shop: expense.shop, expenseId: expense.id };
  }

  private centsOf(item: RefundableItem): number {
    return this.moneyService.centsOf(this.textOf(item)) ?? 0;
  }
}
