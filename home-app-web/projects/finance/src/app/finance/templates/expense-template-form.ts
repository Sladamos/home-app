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
import { AppIcon, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { EXPENSE_PURPOSES, ExpensePurpose, ExpenseTemplate } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { AccountSelect } from '../dialog/account-select';
import { AmountField } from '../dialog/amount-field';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { OperationDraftService } from '../dialog/operation-draft.service';
import { OperationTextService } from '../operations/operation-text.service';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { PurposeChips } from '../shared/purpose-chips';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';

interface TemplateDraft {
  readonly title: string;
  readonly shop: string;
  readonly amount: string;
  readonly accountId: string;
  readonly kindId: string;
  readonly purpose: ExpensePurpose | '';
}

const NEW_DRAFT: TemplateDraft = {
  title: '',
  shop: '',
  amount: '',
  accountId: '',
  kindId: '',
  purpose: '',
};

@Component({
  selector: 'app-expense-template-form',
  imports: [
    A11yModule,
    AccountSelect,
    AmountField,
    AppIcon,
    FinanceModal,
    PurposeChips,
    TranslocoDirective,
  ],
  templateUrl: './expense-template-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ExpenseTemplateForm implements OnInit {
  private readonly financeService = inject(FinanceService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly operationDraftService = inject(OperationDraftService);
  private readonly operationTextService = inject(OperationTextService);
  private readonly moneyService = inject(MoneyService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly templateId = input<string | null>(null);
  readonly expenseId = input<string | null>(null);
  private readonly newTemplateId = crypto.randomUUID();

  protected readonly purposes = EXPENSE_PURPOSES;
  protected readonly shops = this.financeService.shops;
  protected readonly draft = signal<TemplateDraft>(NEW_DRAFT);
  private readonly start = signal<TemplateDraft>(NEW_DRAFT);
  protected readonly submitted = signal(false);
  protected readonly kinds = computed(() =>
    this.financeService
      .kinds()
      .filter((kind) => !kind.archived || kind.id === this.draft().kindId)
      .sort((first, second) => first.name.localeCompare(second.name)),
  );
  protected readonly cents = computed(() => this.moneyService.centsOf(this.draft().amount) ?? 0);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.start()),
  );

  ngOnInit(): void {
    const draft = this.editedDraft() ?? this.expenseDraft() ?? this.emptyDraft();
    this.draft.set(draft);
    this.start.set(draft);
  }

  protected change(change: Partial<TemplateDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeText(field: 'title' | 'shop', event: Event): void {
    this.change({ [field]: (event.target as HTMLInputElement).value });
  }

  protected changeKind(event: Event): void {
    const kind = this.financeService.kindOf((event.target as HTMLSelectElement).value);
    if (kind) {
      this.change({ kindId: kind.id, purpose: kind.purpose });
    }
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const { title, shop, accountId, kindId, purpose } = this.draft();
    const amount = this.cents();
    if (!title.trim() || !amount || !accountId || !kindId || !purpose) {
      return;
    }
    const template: ExpenseTemplate = {
      id: this.templateId() ?? this.newTemplateId,
      title: title.trim(),
      shop: shop.trim(),
      amount,
      accountId,
      kindId,
      purpose,
    };
    const saving = this.financePlanService.saveExpenseTemplate(template);
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected remove(): void {
    const removed = this.financePlanService.expenseTemplateOf(this.templateId());
    if (!removed) {
      return;
    }
    const removing = this.financePlanService.removeExpenseTemplate(removed.id);
    this.financeSavingService.save(removing, () => {
      this.financeDialogService.close();
      this.toastService.show({
        messageKey: 'finance.toast.removedItem',
        params: { name: removed.title },
        undo: () => this.bringBack(removed),
      });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }

  private editedDraft(): TemplateDraft | undefined {
    const edited = this.financePlanService.expenseTemplateOf(this.templateId());
    if (!edited) {
      return undefined;
    }
    const { title, shop, accountId, kindId, purpose } = edited;
    const amount = this.moneyService.fieldText(edited.amount);
    return { title, shop, amount, accountId, kindId, purpose };
  }

  private expenseDraft(): TemplateDraft | undefined {
    const expense = this.financeService.operationOf(this.expenseId() ?? '');
    if (!expense) {
      return undefined;
    }
    const [{ name, kindId, purpose }] = expense.parts;
    const shownTitle = this.operationTextService.titleOf(expense);
    return {
      title: expense.title || name || expense.shop || shownTitle,
      shop: expense.shop,
      amount: this.moneyService.fieldText(expense.amount),
      accountId: expense.fromId ?? '',
      kindId,
      purpose,
    };
  }

  private emptyDraft(): TemplateDraft {
    return { ...NEW_DRAFT, accountId: this.operationDraftService.empty('EXPENSE').fromId };
  }

  private bringBack(removed: ExpenseTemplate): void {
    const saving = this.financePlanService.saveExpenseTemplate(removed);
    this.financeSavingService.save(saving, () => undefined);
  }
}
