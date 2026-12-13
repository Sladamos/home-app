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
import { ClockService, DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinancePlanService } from '../data/finance-plan.service';
import { AmountField } from '../dialog/amount-field';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';

interface GoalDraft {
  readonly name: string;
  readonly amount: string;
  readonly startDate: string;
  readonly deadline: string;
}

@Component({
  selector: 'app-goal-form',
  imports: [A11yModule, AmountField, DateField, FinanceModal, TranslocoDirective],
  templateUrl: './goal-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GoalForm implements OnInit {
  private readonly financePlanService = inject(FinancePlanService);
  private readonly moneyService = inject(MoneyService);
  private readonly clockService = inject(ClockService);
  private readonly financeDialogService = inject(FinanceDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly financeSavingService = inject(FinanceSavingService);

  readonly goalId = input<string | null>(null);
  private readonly newGoalId = crypto.randomUUID();

  protected readonly draft = signal<GoalDraft>({
    name: '',
    amount: '',
    startDate: this.clockService.today(),
    deadline: '',
  });
  private readonly start = signal<GoalDraft>(this.draft());
  protected readonly submitted = signal(false);
  protected readonly cents = computed(() => this.moneyService.centsOf(this.draft().amount) ?? 0);
  protected readonly deadlineTooEarly = computed(() => {
    const { startDate, deadline } = this.draft();
    return deadline !== '' && deadline <= startDate;
  });
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.start()),
  );

  ngOnInit(): void {
    const edited = this.financePlanService.goalOf(this.goalId());
    if (edited) {
      const { name, startDate, deadline } = edited;
      const amount = this.moneyService.fieldText(edited.target);
      const draft = { name, amount, startDate, deadline };
      this.draft.set(draft);
      this.start.set(draft);
    }
  }

  protected change(change: Partial<GoalDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected changeName(event: Event): void {
    this.change({ name: (event.target as HTMLInputElement).value });
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const { name, startDate, deadline } = this.draft();
    const target = this.cents();
    if (!name.trim() || !target || this.deadlineTooEarly()) {
      return;
    }
    const id = this.goalId() ?? this.newGoalId;
    const entries = this.financePlanService.goalOf(id)?.entries ?? [];
    const goal = { id, name: name.trim(), target, startDate, deadline, entries };
    const saving = this.financePlanService.saveGoal(goal);
    this.financeSavingService.save(saving, () => {
      this.close();
      this.toastService.show({ messageKey: 'finance.toast.saved' });
    });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.close());
  }

  private close(): void {
    const goalId = this.goalId();
    if (goalId) {
      this.financeDialogService.openGoal(goalId);
      return;
    }
    this.financeDialogService.close();
  }
}
