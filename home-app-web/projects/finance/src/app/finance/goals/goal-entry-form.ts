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
import { FinancePlanService } from '../data/finance-plan.service';
import { AmountField } from '../dialog/amount-field';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';

interface GoalEntryDraft {
  readonly amount: string;
  readonly date: string;
}

@Component({
  selector: 'app-goal-entry-form',
  imports: [AmountField, DateField, FinanceModal, TranslocoDirective],
  templateUrl: './goal-entry-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GoalEntryForm implements OnInit {
  private readonly financePlanService = inject(FinancePlanService);
  private readonly moneyService = inject(MoneyService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly goalId = input.required<string>();
  readonly entryId = input<string | null>(null);
  private readonly newEntryId = crypto.randomUUID();

  protected readonly goal = computed(() => this.financePlanService.goalOf(this.goalId()));
  protected readonly draft = signal<GoalEntryDraft>({
    amount: '',
    date: inject(ClockService).today(),
  });
  private readonly start = signal<GoalEntryDraft>(this.draft());
  protected readonly submitted = signal(false);
  protected readonly cents = computed(() => this.moneyService.centsOf(this.draft().amount) ?? 0);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.start()),
  );

  ngOnInit(): void {
    const edited = this.goal()?.entries.find((entry) => entry.id === this.entryId());
    if (edited) {
      const draft = { amount: this.moneyService.fieldText(edited.amount), date: edited.date };
      this.draft.set(draft);
      this.start.set(draft);
    }
  }

  protected change(change: Partial<GoalEntryDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const amount = this.cents();
    if (!amount) {
      return;
    }
    const entry = { id: this.entryId() ?? this.newEntryId, amount, date: this.draft().date };
    const saving = this.financePlanService.saveGoalEntry(this.goalId(), entry);
    this.financeSavingService.save(saving, () => {
      this.financeDialogService.openGoal(this.goalId());
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () =>
      this.financeDialogService.openGoal(this.goalId()),
    );
  }
}
