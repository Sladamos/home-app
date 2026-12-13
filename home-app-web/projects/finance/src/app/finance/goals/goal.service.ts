import { Injectable, computed, inject } from '@angular/core';
import { ClockService } from '@home-app/shell';
import { Goal } from '../data/finance-models';
import { FinancePlanService } from '../data/finance-plan.service';

export interface GoalProgress {
  readonly goal: Goal;
  readonly saved: number;
  readonly missing: number;
  readonly share: number;
  readonly late: boolean;
  readonly perMonth: number | null;
}

const MONTHS_IN_YEAR = 12;
const FULL = 100;

@Injectable({ providedIn: 'root' })
export class GoalService {
  private readonly financePlanService = inject(FinancePlanService);
  private readonly clockService = inject(ClockService);

  readonly progresses = computed<GoalProgress[]>(() => {
    const progresses = this.financePlanService.goals().map((goal) => this.progressOf(goal));
    return [
      ...progresses.filter(({ missing }) => missing > 0),
      ...progresses.filter(({ missing }) => missing === 0),
    ];
  });

  of(goalId: string): GoalProgress | undefined {
    return this.progresses().find(({ goal }) => goal.id === goalId);
  }

  private progressOf(goal: Goal): GoalProgress {
    const { target, deadline, startDate } = goal;
    const saved = goal.entries.reduce((sum, { amount }) => sum + amount, 0);
    const missing = Math.max(0, target - saved);
    const today = this.clockService.today();
    const from = startDate > today ? startDate : today;
    const late = missing > 0 && deadline !== '' && deadline < today;
    const planned = missing > 0 && deadline !== '' && !late;
    return {
      goal,
      saved,
      missing,
      late,
      share: Math.min(FULL, (FULL * saved) / target),
      perMonth: planned ? Math.ceil(missing / this.monthsBetween(from, deadline)) : null,
    };
  }

  private monthsBetween(from: string, to: string): number {
    const [fromYear, fromMonth, fromDay] = from.split('-').map(Number);
    const [toYear, toMonth, toDay] = to.split('-').map(Number);
    const months = (toYear - fromYear) * MONTHS_IN_YEAR + toMonth - fromMonth;
    return Math.max(1, months + (toDay > fromDay ? 1 : 0));
  }
}
