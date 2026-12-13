import { Injectable, computed, inject } from '@angular/core';
import { ExpenseKind } from '../data/finance-models';
import { FinanceService } from '../data/finance.service';
import { PeriodService } from '../period/period.service';
import { SummaryService } from '../summary/summary.service';

export const LIMIT_STATES = ['FINE', 'CLOSE', 'EXCEEDED'] as const;
export type LimitState = (typeof LIMIT_STATES)[number];

export interface LimitUse {
  readonly kind: ExpenseKind | null;
  readonly limit: number;
  readonly spent: number;
  readonly share: number;
  readonly state: LimitState;
}

const CLOSE_TO_LIMIT = 80;

@Injectable({ providedIn: 'root' })
export class LimitService {
  private readonly financeService = inject(FinanceService);
  private readonly periodService = inject(PeriodService);
  private readonly summaryService = inject(SummaryService);

  readonly uses = computed<LimitUse[]>(() => {
    const { want, kinds } = this.financeService.monthlyLimits();
    const spentOnWants = this.summaryService
      .spentByPurpose()
      .filter(({ purpose }) => purpose === 'WANT')
      .reduce((sum, { amount }) => sum + amount, 0);
    const wantUses =
      want === null ? [] : [this.useOf({ kind: null, monthly: want, spent: spentOnWants })];
    const kindUses = kinds.flatMap(({ kindId, amount }) => {
      const kind = this.financeService.kindOf(kindId);
      return kind ? [this.useOf({ kind, monthly: amount, spent: this.spentOn(kindId) })] : [];
    });
    return [...wantUses, ...kindUses].sort((first, second) => second.share - first.share);
  });

  private readonly months = computed(() =>
    this.periodService
      .daysOf(this.periodService.current())
      .map((day) => day.split('-').map(Number))
      .reduce((sum, [year, month]) => sum + 1 / new Date(year, month, 0).getDate(), 0),
  );

  monthlyLimitOf(kindId: string): number | null {
    const { kinds } = this.financeService.monthlyLimits();
    return kinds.find((limit) => limit.kindId === kindId)?.amount ?? null;
  }

  private useOf({
    kind,
    monthly,
    spent,
  }: {
    readonly kind: ExpenseKind | null;
    readonly monthly: number;
    readonly spent: number;
  }): LimitUse {
    const limit = Math.max(1, Math.round(monthly * this.months()));
    const share = (100 * spent) / limit;
    const state = share > 100 ? 'EXCEEDED' : share >= CLOSE_TO_LIMIT ? 'CLOSE' : 'FINE';
    return { kind, limit, spent, share, state };
  }

  private spentOn(kindId: string): number {
    return this.summaryService.spentByKind().find(({ kind }) => kind.id === kindId)?.amount ?? 0;
  }
}
