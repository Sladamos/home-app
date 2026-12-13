import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { AppIcon, LocalFormatService, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Goal, GoalEntry } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { FinanceModal } from '../shared/finance-modal';
import { FinanceSavingService } from '../shared/finance-saving.service';
import { MoneyService } from '../shared/money.service';
import { GoalProgressBar } from './goal-progress';
import { GoalService } from './goal.service';

@Component({
  selector: 'app-goal-details',
  imports: [AppIcon, FinanceModal, GoalProgressBar, TranslocoDirective],
  templateUrl: './goal-details.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GoalDetails {
  private readonly goalService = inject(GoalService);
  private readonly financePlanService = inject(FinancePlanService);
  private readonly financeSavingService = inject(FinanceSavingService);
  private readonly toastService = inject(ToastService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly moneyService = inject(MoneyService);

  readonly goalId = input.required<string>();
  protected readonly progress = computed(() => this.goalService.of(this.goalId()));
  protected readonly entries = computed(() =>
    [...(this.progress()?.goal.entries ?? [])].sort((first, second) =>
      second.date.localeCompare(first.date),
    ),
  );

  protected removeEntry(entry: GoalEntry): void {
    const goalId = this.goalId();
    const removing = this.financePlanService.removeGoalEntry(goalId, entry.id);
    this.financeSavingService.save(removing, () =>
      this.toastService.show({
        messageKey: 'finance.toast.removedItem',
        params: { name: this.moneyService.text(entry.amount) },
        undo: () => {
          const saving = this.financePlanService.saveGoalEntry(goalId, entry);
          this.financeSavingService.save(saving, () => undefined);
        },
      }),
    );
  }

  protected remove(goal: Goal): void {
    const removing = this.financePlanService.removeGoal(goal.id);
    this.financeSavingService.save(removing, () => {
      this.financeDialogService.close();
      this.toastService.show({
        messageKey: 'finance.toast.removedItem',
        params: { name: goal.name },
        undo: () => {
          const saving = this.financePlanService.bringBackGoal(goal);
          this.financeSavingService.save(saving, () => undefined);
        },
      });
    });
  }
}
