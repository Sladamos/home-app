import { Injectable, inject } from '@angular/core';
import { Swim } from '../data/sport-models';
import { SportDayService } from '../shared/sport-day.service';

const WEEKS = 12;

export interface WeekTotal {
  readonly weekStart: string;
  readonly metres: number;
}

@Injectable({ providedIn: 'root' })
export class SwimStatsService {
  private readonly sportDayService = inject(SportDayService);

  pace(swim: Swim): number {
    return (swim.durationSeconds / swim.distance) * 100;
  }

  fastest(swims: readonly Swim[]): Swim | undefined {
    return swims.reduce<Swim | undefined>(
      (best, swim) => (!best || this.pace(swim) < this.pace(best) ? swim : best),
      undefined,
    );
  }

  longest(swims: readonly Swim[]): Swim | undefined {
    return swims.reduce<Swim | undefined>(
      (best, swim) => (!best || swim.distance > best.distance ? swim : best),
      undefined,
    );
  }

  ofYear(swims: readonly Swim[], year: string): readonly Swim[] {
    return swims.filter((swim) => swim.day.startsWith(`${year}-`));
  }

  metres(swims: readonly Swim[]): number {
    return swims.reduce((total, swim) => total + swim.distance, 0);
  }

  seconds(swims: readonly Swim[]): number {
    return swims.reduce((total, swim) => total + swim.durationSeconds, 0);
  }

  weeks(swims: readonly Swim[], today: string): readonly WeekTotal[] {
    const thisWeek = this.sportDayService.weekStart(today);
    return Array.from({ length: WEEKS }, (_, index) => {
      const weekStart = this.sportDayService.addDays(thisWeek, (index - WEEKS + 1) * 7);
      const weekEnd = this.sportDayService.addDays(weekStart, 6);
      const inWeek = swims.filter((swim) => swim.day >= weekStart && swim.day <= weekEnd);
      return { weekStart, metres: this.metres(inWeek) };
    });
  }

  frontCrawlOldestFirst(swims: readonly Swim[]): readonly Swim[] {
    const kept = swims.filter((swim) => swim.style === 'FRONT_CRAWL');
    return [...kept].sort((first, second) => first.day.localeCompare(second.day));
  }
}
