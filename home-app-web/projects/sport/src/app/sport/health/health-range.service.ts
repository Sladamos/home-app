import { Injectable, inject } from '@angular/core';
import { SportDayService } from '../shared/sport-day.service';

export const HEALTH_RANGES = ['month', 'quarter', 'year', 'all'] as const;
export type HealthRange = (typeof HEALTH_RANGES)[number];

const RANGE_DAYS: Readonly<Record<HealthRange, number | null>> = {
  month: 30,
  quarter: 90,
  year: 365,
  all: null,
};

@Injectable({ providedIn: 'root' })
export class HealthRangeService {
  private readonly sportDayService = inject(SportDayService);

  firstDayOf(range: HealthRange, today: string): string {
    const days = RANGE_DAYS[range];
    return days === null ? '' : this.sportDayService.addDays(today, -days);
  }
}
