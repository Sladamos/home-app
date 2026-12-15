import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { AppIcon, DateField, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Assignment, EXPENSE_PURPOSES, ExpensePurpose } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { AmountField } from '../dialog/amount-field';
import { AssignmentStart, FinanceDialogService } from '../dialog/finance-dialog.service';
import { PeriodService } from '../period/period.service';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { PurposeChips } from '../shared/purpose-chips';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { SummaryService } from './summary.service';

interface AssignmentDraft {
  readonly purpose: ExpensePurpose | '';
  readonly amount: string;
  readonly date: string;
}

@Component({
  selector: 'app-assignment-form',
  imports: [AmountField, AppIcon, DateField, FinanceModal, PurposeChips, TranslocoDirective],
  templateUrl: './assignment-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class AssignmentForm implements OnInit {
  private readonly financeService = inject(FinanceService);
  private readonly summaryService = inject(SummaryService);
  private readonly periodService = inject(PeriodService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);
  protected readonly moneyService = inject(MoneyService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly start = input.required<AssignmentStart>();
  private readonly newAssignmentId = crypto.randomUUID();

  protected readonly purposes = EXPENSE_PURPOSES;
  protected readonly draft = signal<AssignmentDraft>({ purpose: '', amount: '', date: '' });
  private readonly untouched = signal<AssignmentDraft>(this.draft());
  protected readonly submitted = signal(false);
  protected readonly account = computed(() =>
    this.financeService.accountOf(this.start().accountId),
  );
  protected readonly pools = computed(() =>
    this.summaryService.poolsOfAccount(this.start().accountId),
  );
  protected readonly assignments = computed(() =>
    this.summaryService.assignmentsOf(this.start().accountId),
  );
  protected readonly cents = computed(() =>
    this.draft().amount.trim()
      ? (this.moneyService.centsOf(this.draft().amount) ?? 0)
      : Math.max(0, this.pools().UNKNOWN),
  );
  protected readonly dateFits = computed(() => this.periodService.contains(this.draft().date));
  protected readonly changed = computed(() => {
    const { purpose, amount, date } = this.untouched();
    const draft = this.draft();
    return draft.purpose !== purpose || draft.amount !== amount || draft.date !== date;
  });

  ngOnInit(): void {
    const { purpose = '', amount } = this.start();
    const { to } = this.periodService.current();
    const { today } = this.periodService;
    const draft: AssignmentDraft = {
      purpose,
      amount: amount ? this.moneyService.fieldText(amount) : '',
      date: to < today ? to : today,
    };
    this.draft.set(draft);
    this.untouched.set(draft);
  }

  protected change(change: Partial<AssignmentDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const { purpose, date } = this.draft();
    const amount = this.cents();
    if (!purpose || !amount || !this.dateFits()) {
      return;
    }
    const { accountId } = this.start();
    const assignment = { id: this.newAssignmentId, accountId, purpose, amount, date };
    const saving = this.financeService.saveAssignment(assignment);
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected remove(assignment: Assignment): void {
    const removing = this.financeService.removeAssignment(assignment.id);
    this.financeSavingService.save(removing, () =>
      this.toastService.show({
        messageKey: 'finance.toast.removed',
        params: { title: this.moneyService.text(assignment.amount) },
        undo: () => this.bringBack(assignment),
      }),
    );
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.financeDialogService.close());
  }

  private bringBack(assignment: Assignment): void {
    const saving = this.financeService.saveAssignment(assignment);
    this.financeSavingService.save(saving, () => undefined);
  }
}
