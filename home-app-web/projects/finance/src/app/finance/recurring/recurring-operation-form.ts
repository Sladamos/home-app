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
import { Observable } from 'rxjs';
import {
  EXPENSE_PURPOSES,
  ExpensePurpose,
  INCOME_SOURCES,
  IncomeSource,
  RecurringExpense,
  RecurringIncome,
  RecurringType,
} from '../data/finance-models';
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
import { IncomeStepDraft, IncomeStepDraftService } from './income-step-draft.service';
import { IncomeStepsField } from './income-steps-field';
import { RecurringDateService } from './recurring-date.service';

interface RecurringDraft {
  readonly type: RecurringType;
  readonly title: string;
  readonly amount: string;
  readonly accountId: string;
  readonly kindId: string;
  readonly purpose: ExpensePurpose | '';
  readonly source: IncomeSource;
  readonly startDate: string;
  readonly dayOfMonth: number;
  readonly steps: readonly IncomeStepDraft[];
}

interface RecurringRemoval {
  readonly title: string;
  readonly removing: () => Observable<void>;
  readonly bringingBack: () => Observable<void>;
}

const NEW_DRAFT: RecurringDraft = {
  type: 'EXPENSE',
  title: '',
  amount: '',
  accountId: '',
  kindId: '',
  purpose: '',
  source: 'SALARY',
  startDate: '',
  dayOfMonth: 1,
  steps: [],
};

const LAST_DAY = 31;

@Component({
  selector: 'app-recurring-operation-form',
  imports: [
    A11yModule,
    AccountSelect,
    AmountField,
    AppIcon,
    DateField,
    FinanceModal,
    IncomeStepsField,
    PurposeChips,
    TranslocoDirective,
  ],
  templateUrl: './recurring-operation-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RecurringOperationForm implements OnInit {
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
  private readonly incomeStepDraftService = inject(IncomeStepDraftService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly recurringId = input<string | null>(null);
  readonly recurringType = input<RecurringType>('EXPENSE');
  private readonly newRecurringId = crypto.randomUUID();

  protected readonly types: readonly RecurringType[] = ['EXPENSE', 'INCOME'];
  protected readonly purposes = EXPENSE_PURPOSES;
  protected readonly sources = INCOME_SOURCES;
  protected readonly days = Array.from({ length: LAST_DAY }, (_, index) => index + 1);
  protected readonly draft = signal<RecurringDraft>(NEW_DRAFT);
  private readonly start = signal<RecurringDraft>(NEW_DRAFT);
  protected readonly submitted = signal(false);
  protected readonly isIncome = computed(() => this.draft().type === 'INCOME');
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
  private readonly editedExpense = computed(() =>
    this.recurringType() === 'EXPENSE'
      ? this.financePlanService.recurringExpenseOf(this.recurringId())
      : undefined,
  );
  private readonly editedIncome = computed(() =>
    this.recurringType() === 'INCOME'
      ? this.financePlanService.recurringIncomeOf(this.recurringId())
      : undefined,
  );
  private readonly edited = computed(() => this.editedExpense() ?? this.editedIncome());
  protected readonly headingKey = computed(() =>
    this.edited() ? 'finance.recurring.edit' : 'finance.recurring.new',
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
  protected readonly waitingAtOnce = computed(() =>
    this.recurringDateService.dueUntilToday(this.nextDate(), this.draft().dayOfMonth),
  );

  ngOnInit(): void {
    const draft = this.editedDraft() ?? this.newDraft();
    this.draft.set(draft);
    this.start.set(draft);
  }

  protected change(change: Partial<RecurringDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeType(type: RecurringType): void {
    this.change({ type });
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

  protected changeSource(event: Event): void {
    this.change({ source: (event.target as HTMLSelectElement).value as IncomeSource });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const { title, accountId, kindId, purpose } = this.draft();
    const filled = title.trim() && this.cents() && accountId;
    const expenseFilled = this.isIncome() || (kindId && purpose);
    const stepsFilled =
      !this.isIncome() ||
      this.incomeStepDraftService.allValid(this.draft().steps, accountId, this.cents());
    if (!filled || !expenseFilled || !stepsFilled) {
      return;
    }
    const saving = this.isIncome()
      ? this.financeService.saveRecurringIncome(this.recurringIncome())
      : this.financeService.saveRecurringExpense(this.recurringExpense());
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected remove(): void {
    const removal = this.removal();
    if (!removal) {
      return;
    }
    this.financeSavingService.save(removal.removing(), () => {
      this.financeDialogService.close();
      this.toastService.show({
        messageKey: 'finance.toast.removedItem',
        params: { name: removal.title },
        undo: () => this.financeSavingService.save(removal.bringingBack(), () => undefined),
      });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }

  private removal(): RecurringRemoval | undefined {
    const expense = this.editedExpense();
    const income = this.editedIncome();
    if (expense) {
      return {
        title: expense.title,
        removing: () => this.financePlanService.removeRecurringExpense(expense.id),
        bringingBack: () => this.financeService.saveRecurringExpense(expense),
      };
    }
    if (income) {
      return {
        title: income.title,
        removing: () => this.financePlanService.removeRecurringIncome(income.id),
        bringingBack: () => this.financeService.saveRecurringIncome(income),
      };
    }
    return undefined;
  }

  private editedDraft(): RecurringDraft | undefined {
    const expense = this.editedExpense();
    const income = this.editedIncome();
    const edited = expense ?? income;
    if (!edited) {
      return undefined;
    }
    return {
      ...NEW_DRAFT,
      type: this.recurringType(),
      title: edited.title,
      amount: this.moneyService.fieldText(edited.amount),
      accountId: edited.accountId,
      kindId: expense?.kindId ?? '',
      purpose: expense?.purpose ?? '',
      source: income?.source ?? NEW_DRAFT.source,
      startDate: edited.startDate,
      dayOfMonth: edited.dayOfMonth,
      steps: this.incomeStepDraftService.draftsOf(income?.steps ?? []),
    };
  }

  private newDraft(): RecurringDraft {
    const today = this.clockService.today();
    return {
      ...NEW_DRAFT,
      type: this.recurringType(),
      accountId: this.operationDraftService.empty('EXPENSE').fromId,
      startDate: today,
      dayOfMonth: this.dayOf(today),
    };
  }

  private recurringExpense(): RecurringExpense {
    const { title, accountId, kindId, purpose, startDate, dayOfMonth } = this.draft();
    return {
      id: this.recurringId() ?? this.newRecurringId,
      title: title.trim(),
      amount: this.cents(),
      accountId,
      kindId,
      purpose: purpose as ExpensePurpose,
      startDate,
      dayOfMonth,
      nextDate: this.nextDate(),
    };
  }

  private recurringIncome(): RecurringIncome {
    const { title, accountId, source, startDate, dayOfMonth, steps } = this.draft();
    return {
      id: this.recurringId() ?? this.newRecurringId,
      title: title.trim(),
      amount: this.cents(),
      accountId,
      source,
      startDate,
      dayOfMonth,
      nextDate: this.nextDate(),
      steps: this.incomeStepDraftService.stepsOf(steps),
    };
  }

  private dayOf(date: string): number {
    return Number(date.slice(-2));
  }
}
