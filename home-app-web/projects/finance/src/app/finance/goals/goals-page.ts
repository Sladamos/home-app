import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { GoalProgressBar } from './goal-progress';
import { GoalService } from './goal.service';

@Component({
  selector: 'app-goals-page',
  imports: [AppIcon, GoalProgressBar, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('finance.goal.many') }}</h2>
        <button
          type="button"
          class="btn primary"
          data-testid="add-goal"
          (click)="financeDialogService.editGoal(null)"
        >
          <app-icon name="plus" />{{ t('finance.goal.add') }}
        </button>
      </div>
      <div class="goals">
        @for (progress of goalService.progresses(); track progress.goal.id) {
          <section class="chart-card goal" data-testid="goal">
            <button
              type="button"
              class="goal-open"
              data-testid="open-goal"
              (click)="financeDialogService.openGoal(progress.goal.id)"
            >
              <strong>{{ progress.goal.name }}</strong>
              <app-goal-progress [progress]="progress" />
            </button>
            @if (progress.missing) {
              <button
                type="button"
                class="btn"
                data-testid="put-aside"
                (click)="financeDialogService.putAside(progress.goal.id, null)"
              >
                {{ t('finance.goal.putAside') }}
              </button>
            }
          </section>
        } @empty {
          <div class="empty" data-testid="no-goals">
            <strong>{{ t('finance.goal.none') }}</strong>
          </div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GoalsPage {
  protected readonly goalService = inject(GoalService);
  protected readonly financeDialogService = inject(FinanceDialogService);
}
