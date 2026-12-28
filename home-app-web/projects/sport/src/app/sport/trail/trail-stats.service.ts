import { Injectable } from '@angular/core';
import { Route, Trip } from '../data/sport-models';

export const EVEREST_METRES = 8849;

export interface TrailYear {
  readonly trips: readonly Trip[];
  readonly metres: number;
  readonly climb: number;
  readonly seconds: number;
  readonly speed: number | null;
}

export interface RouteDone {
  readonly times: number;
  readonly lastDay: string | null;
}

@Injectable({ providedIn: 'root' })
export class TrailStatsService {
  ofYear(trips: readonly Trip[], year: string): TrailYear {
    const ofYear = trips.filter((trip) => trip.day.startsWith(year));
    const metres = ofYear.reduce((sum, trip) => sum + trip.track.distance, 0);
    const climb = ofYear.reduce((sum, trip) => sum + trip.track.climb, 0);
    const timed = ofYear.filter((trip) => trip.durationSeconds !== null);
    const seconds = timed.reduce((sum, trip) => sum + (trip.durationSeconds ?? 0), 0);
    const timedMetres = timed.reduce((sum, trip) => sum + trip.track.distance, 0);
    const speed = seconds ? timedMetres / 1000 / (seconds / 3600) : null;
    return { trips: ofYear, metres, climb, seconds, speed };
  }

  everestShare(climb: number): number {
    return Math.round((climb / EVEREST_METRES) * 100);
  }

  highest(trips: readonly Trip[]): Trip | null {
    const withHeights = trips.filter((trip) => trip.track.highest !== null);
    return withHeights.reduce<Trip | null>(
      (best, trip) =>
        !best || (trip.track.highest ?? 0) > (best.track.highest ?? 0) ? trip : best,
      null,
    );
  }

  longest(trips: readonly Trip[]): Trip | null {
    return trips.reduce<Trip | null>(
      (best, trip) => (!best || trip.track.distance > best.track.distance ? trip : best),
      null,
    );
  }

  speedOf(trip: Trip): number | null {
    return trip.durationSeconds ? trip.track.distance / 1000 / (trip.durationSeconds / 3600) : null;
  }

  done(route: Route, trips: readonly Trip[]): RouteDone {
    const along = trips.filter((trip) => trip.routeId === route.id);
    const lastDay = along.reduce<string | null>(
      (latest, trip) => (!latest || trip.day > latest ? trip.day : latest),
      null,
    );
    return { times: along.length, lastDay };
  }

  regions(routes: readonly Route[]): readonly string[] {
    const named = routes.map((route) => route.region).filter(Boolean);
    return [...new Set(named)].sort((first, second) => first.localeCompare(second));
  }
}
