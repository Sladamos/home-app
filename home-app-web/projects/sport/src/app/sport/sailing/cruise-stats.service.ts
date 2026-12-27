import { Injectable, inject } from '@angular/core';
import { Cruise } from '../data/sport-models';
import { SailingGeometryService } from './sailing-geometry.service';

const DAY = 86_400_000;

export interface CruiseState {
  readonly kind: 'done' | 'underWay' | 'ahead';
  readonly daysAhead: number;
}

export interface CruiseSummary {
  readonly cruises: number;
  readonly miles: number;
  readonly hours: number;
  readonly nightHours: number;
  readonly days: number;
  readonly ports: number;
}

@Injectable({ providedIn: 'root' })
export class CruiseStatsService {
  private readonly sailingGeometryService = inject(SailingGeometryService);

  stateOf(cruise: Cruise, today: string): CruiseState {
    if (cruise.to < today) {
      return { kind: 'done', daysAhead: 0 };
    }
    if (cruise.from <= today) {
      return { kind: 'underWay', daysAhead: 0 };
    }
    return { kind: 'ahead', daysAhead: this.daysBetween(today, cruise.from) };
  }

  daysOf(cruise: Cruise): number {
    return this.daysBetween(cruise.from, cruise.to) + 1;
  }

  summaryOf(cruises: readonly Cruise[], today: string): CruiseSummary {
    const done = cruises.filter((cruise) => this.stateOf(cruise, today).kind === 'done');
    const ports = new Set(
      done.flatMap((cruise) => cruise.waypoints.map((point) => point.name).filter(Boolean)),
    );
    return {
      cruises: done.length,
      miles: done.reduce(
        (sum, cruise) => sum + this.sailingGeometryService.miles(cruise.waypoints),
        0,
      ),
      hours: done.reduce((sum, cruise) => sum + (cruise.hours ?? 0), 0),
      nightHours: done.reduce((sum, cruise) => sum + (cruise.nightHours ?? 0), 0),
      days: done.reduce((sum, cruise) => sum + this.daysOf(cruise), 0),
      ports: ports.size,
    };
  }

  chosen(cruises: readonly Cruise[], id: string | null, today: string): Cruise | null {
    const asked = cruises.find((cruise) => cruise.id === id);
    if (asked) {
      return asked;
    }
    const ahead = cruises
      .filter((cruise) => this.stateOf(cruise, today).kind !== 'done')
      .sort((first, second) => first.from.localeCompare(second.from));
    return ahead[0] ?? cruises[0] ?? null;
  }

  private daysBetween(from: string, to: string): number {
    return Math.round((Date.parse(to) - Date.parse(from)) / DAY);
  }
}
