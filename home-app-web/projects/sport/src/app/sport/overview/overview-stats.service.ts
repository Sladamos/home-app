import { Injectable, inject } from '@angular/core';
import { Cruise, Swim, Trip, Workout } from '../data/sport-models';
import { CruiseStatsService } from '../sailing/cruise-stats.service';
import { SportDayService } from '../shared/sport-day.service';

const HEAT_WEEKS = 18;
const COUNTED_WEEKS = 12;
const WEEK_DAYS = 7;

export type ActivityKind = 'SWIM' | 'GYM' | 'HIKE' | 'RIDE' | 'SAIL';
export const WEEKLY_KINDS = ['SWIM', 'GYM', 'HIKE', 'RIDE'] as const;
export type WeeklyKind = (typeof WEEKLY_KINDS)[number];

export interface SportRecords {
  readonly swims: readonly Swim[];
  readonly workouts: readonly Workout[];
  readonly trips: readonly Trip[];
  readonly cruises: readonly Cruise[];
}

export interface Activity {
  readonly kind: ActivityKind;
  readonly id: string;
  readonly day: string;
}

export interface HeatDay {
  readonly day: string;
  readonly kinds: readonly ActivityKind[];
  readonly future: boolean;
}

export type WeekSessions = { readonly start: string } & Readonly<Record<WeeklyKind, number>>;

@Injectable({ providedIn: 'root' })
export class OverviewStatsService {
  private readonly sportDayService = inject(SportDayService);
  private readonly cruiseStatsService = inject(CruiseStatsService);

  activitiesOf(records: SportRecords, today: string): readonly Activity[] {
    const finished = records.cruises.filter(
      (cruise) => this.cruiseStatsService.stateOf(cruise, today).kind === 'done',
    );
    const activities: Activity[] = [
      ...records.swims.map((swim) => ({ kind: 'SWIM' as const, id: swim.id, day: swim.day })),
      ...records.workouts.map((workout) => ({
        kind: 'GYM' as const,
        id: workout.id,
        day: workout.day,
      })),
      ...records.trips.map((trip) => ({ kind: trip.kind, id: trip.id, day: trip.day })),
      ...finished.map((cruise) => ({ kind: 'SAIL' as const, id: cruise.id, day: cruise.from })),
    ];
    return activities.sort((first, second) => second.day.localeCompare(first.day));
  }

  heatOf(activities: readonly Activity[], today: string): readonly HeatDay[] {
    const lastWeek = this.sportDayService.weekStart(today);
    const first = this.sportDayService.addDays(lastWeek, -(HEAT_WEEKS - 1) * WEEK_DAYS);
    const oldestFirst = [...activities].reverse();
    return Array.from({ length: HEAT_WEEKS * WEEK_DAYS }, (_, index) => {
      const day = this.sportDayService.addDays(first, index);
      const kinds = oldestFirst
        .filter((activity) => activity.day === day)
        .map((activity) => activity.kind)
        .reverse();
      return { day, kinds, future: day > today };
    });
  }

  weeksOf(activities: readonly Activity[], today: string): readonly WeekSessions[] {
    const lastWeek = this.sportDayService.weekStart(today);
    return Array.from({ length: COUNTED_WEEKS }, (_, index) => {
      const start = this.sportDayService.addDays(lastWeek, (index - COUNTED_WEEKS + 1) * WEEK_DAYS);
      const end = this.sportDayService.addDays(start, WEEK_DAYS - 1);
      const inWeek = activities.filter((activity) => activity.day >= start && activity.day <= end);
      const countOf = (kind: WeeklyKind) =>
        inWeek.filter((activity) => activity.kind === kind).length;
      return {
        start,
        SWIM: countOf('SWIM'),
        GYM: countOf('GYM'),
        HIKE: countOf('HIKE'),
        RIDE: countOf('RIDE'),
      };
    });
  }
}
