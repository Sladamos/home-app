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
import {
  AppIcon,
  ClockService,
  DateField,
  LocalFormatService,
  ToastService,
} from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { EXPENSE_PURPOSES, ExpensePurpose, RecurringExpense } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceService } from '../data/finance.service';
import { AccountSelect } from '../dialog/account-select';
import { AmountField } from '../dialog/amount-field';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { OperationDraftService } from '../dialog/operation-draft.service';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { PurposeChips } from '../shared/purpose-chips';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { RecurringDateService } from './recurring-date.service';

interface RecurringDraft {
  readonly title: string;
  readonly amount: string;
  readonly accountId: string;
  readonly kindId: string;
  readonly purpose: ExpensePurpose | '';
  readonly startDate: string;
  readonly dayOfMonth: number;
}

const NEW_DRAFT: RecurringDraft = {
  title: '',
  amount: '',
  accountId: '',
  kindId: '',
  purpose: '',
  startDate: '',
  dayOfMonth: 1,
};

const LAST_DAY = 31;

@Component({
  selector: 'app-recurring-expense-form',
  imports: [
    A11yModule,
    AccountSelect,
    AmountField,
    AppIcon,
    DateField,
    FinanceModal,
    PurposeChips,
    TranslocoDirective,
  ],
  templateUrl: './recurring-expense-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RecurringExpenseForm implements OnInit {
  private readonly financeService = inject(FinanceService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly operationDraftService = inject(OperationDraftService);
  private readonly moneyService = inject(MoneyService);
  private readonly clockService = inject(ClockService);
  private readonly localFormatService = inject(LocalFormatService);
  private readonly recurringDateService = inject(RecurringDateService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly recurringExpenseId = input<string | null>(null);
  private readonly newRecurringExpenseId = crypto.randomUUID();

  protected readonly purposes = EXPENSE_PURPOSES;
  protected readonly days = Array.from({ length: LAST_DAY }, (_, index) => index + 1);
  protected readonly draft = signal<RecurringDraft>(NEW_DRAFT);
  private readonly start = signal<RecurringDraft>(NEW_DRAFT);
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
  private readonly edited = computed(() =>
    this.financePlanService.recurringExpenseOf(this.recurringExpenseId()),
  );
  protected readonly nextDate = computed(() => {
    const { startDate } = this.draft();
    const edited = this.edited();
    const month = edited?.startDate === startDate ? edited.nextDate : startDate;
    return this.recurringDateService.firstSince(month, this.draft());
  });
  protected readonly nextDateText = computed(() =>
    this.localFormatService.longDate(this.nextDate()),
  );
  protected readonly addedAtOnce = computed(() =>
    this.recurringDateService.dueUntilToday(this.nextDate(), this.draft().dayOfMonth),
  );

  ngOnInit(): void {
    const edited = this.edited();
    const draft: RecurringDraft = edited
      ? {
          title: edited.title,
          amount: this.moneyService.fieldText(edited.amount),
          accountId: edited.accountId,
          kindId: edited.kindId,
          purpose: edited.purpose,
          startDate: edited.startDate,
          dayOfMonth: edited.dayOfMonth,
        }
      : {
          ...NEW_DRAFT,
          accountId: this.operationDraftService.empty('EXPENSE').fromId,
          startDate: this.clockService.today(),
          dayOfMonth: this.dayOf(this.clockService.today()),
        };
    this.draft.set(draft);
    this.start.set(draft);
  }

  protected change(change: Partial<RecurringDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeTitle(event: Event): void {
    this.change({ title: (event.target as HTMLInputElement).value });
  }

  protected changeStartDate(startDate: string): void {
    const { startDate: before, dayOfMonth } = this.draft();
    const sameDay = dayOfMonth === this.dayOf(before);
    this.change({ startDate, dayOfMonth: sameDay ? this.dayOf(startDate) : dayOfMonth });
  }

  protected changeDay(event: Event): void {
    this.change({ dayOfMonth: Number((event.target as HTMLSelectElement).value) });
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
    const { title, accountId, kindId, purpose, startDate, dayOfMonth } = this.draft();
    const amount = this.cents();
    if (!title.trim() || !amount || !accountId || !kindId || !purpose) {
      return;
    }
    const id = this.recurringExpenseId() ?? this.newRecurringExpenseId;
    const recurringExpense: RecurringExpense = {
      id,
      title: title.trim(),
      amount,
      accountId,
      kindId,
      purpose,
      startDate,
      dayOfMonth,
      nextDate: this.nextDate(),
    };
    const saving = this.financeService.saveRecurringExpense(recurringExpense);
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected remove(): void {
    const removed = this.financePlanService.recurringExpenseOf(this.recurringExpenseId());
    if (!removed) {
      return;
    }
    const removing = this.financePlanService.removeRecurringExpense(removed.id);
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

  private dayOf(date: string): number {
    return Number(date.slice(-2));
  }

  private bringBack(removed: RecurringExpense): void {
    const saving = this.financeService.saveRecurringExpense(removed);
    this.financeSavingService.save(saving, () => undefined);
  }
}
