import { Injectable, inject } from '@angular/core';
import { Weight } from '../data/sport-models';
import { SportDayService } from '../shared/sport-day.service';

const AVERAGE_DAYS = 7;

export interface WeightChange {
  readonly weight: Weight;
  readonly change: number | null;
}

@Injectable({ providedIn: 'root' })
export class WeightStatsService {
  private readonly sportDayService = inject(SportDayService);

  since(weights: readonly Weight[], firstDay: string): readonly Weight[] {
    const kept = weights.filter((weight) => weight.day >= firstDay);
    return [...kept].sort((first, second) => first.day.localeCompare(second.day));
  }

  lightest(weights: readonly Weight[]): Weight | undefined {
    return weights.reduce<Weight | undefined>(
      (best, weight) => (!best || weight.grams < best.grams ? weight : best),
      undefined,
    );
  }

  heaviest(weights: readonly Weight[]): Weight | undefined {
    return weights.reduce<Weight | undefined>(
      (best, weight) => (!best || weight.grams > best.grams ? weight : best),
      undefined,
    );
  }

  weekAverages(oldestFirst: readonly Weight[]): readonly number[] {
    return oldestFirst.map((weight) => {
      const firstDay = this.sportDayService.addDays(weight.day, 1 - AVERAGE_DAYS);
      const week = oldestFirst.filter((other) => other.day >= firstDay && other.day <= weight.day);
      return week.reduce((total, other) => total + other.grams, 0) / week.length;
    });
  }

  changes(oldestFirst: readonly Weight[]): readonly WeightChange[] {
    return oldestFirst
      .map((weight, index) => {
        const previous = oldestFirst[index - 1];
        return { weight, change: previous ? weight.grams - previous.grams : null };
      })
      .reverse();
  }
}
