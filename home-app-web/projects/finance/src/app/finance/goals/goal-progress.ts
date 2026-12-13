import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { MoneyService } from '../shared/money.service';
import { GoalProgress } from './goal.service';

@Component({
  selector: 'app-goal-progress',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <span class="goal-amounts">
        <b class="money" data-testid="goal-saved">{{ moneyService.text(progress().saved) }}</b>
        <span class="money">{{
          t('finance.outOf', { amount: moneyService.text(progress().goal.target) })
        }}</span>
      </span>
      <span class="goal-track"><span [style.width.%]="progress().share"></span></span>
      <span class="goal-state" [class.late]="progress().late" data-testid="goal-state">
        @if (progress().missing) {
          {{ t('finance.goal.missing', { amount: moneyService.text(progress().missing) }) }}
          @if (progress().perMonth; as amount) {
            ·
            {{
              t('finance.goal.perMonth', { amount: moneyService.text(amount), date: deadline() })
            }}
          }
          @if (progress().late) {
            · {{ t('finance.goal.late', { date: deadline() }) }}
          }
        } @else {
          {{ t('finance.goal.reached') }}
        }
      </span>
    </ng-container>
  `,
  styles: `
    :host {
      display: grid;
      gap: 8px;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GoalProgressBar {
  protected readonly moneyService = inject(MoneyService);
  private readonly localFormatService = inject(LocalFormatService);

  readonly progress = input.required<GoalProgress>();
  protected readonly deadline = computed(() => {
    const { deadline } = this.progress().goal;
    return deadline ? this.localFormatService.longDate(deadline) : '';
  });
}
