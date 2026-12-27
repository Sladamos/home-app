import { Injectable } from '@angular/core';
import { Route, RoutePlan, TrackPoint, TrailKind, Trip, TripPlan } from '../data/sport-models';

const HOURS_AND_MINUTES = /^(\d{1,3}):([0-5]\d)$/;
const MINUTES = /^\d{1,5}$/;
const HOUR = 3600;
const MINUTE = 60;
const LONGEST_SECONDS = 14 * 24 * HOUR;

export type TrailMode = 'trip' | 'route';

export interface TrailSegment {
  readonly key: string;
  readonly points: readonly TrackPoint[];
  readonly pending: boolean;
}

export interface TrailPart {
  readonly key: string;
  readonly points: readonly TrackPoint[];
}

const LOADED = 'loaded';

export interface TrailDraft {
  readonly name: string;
  readonly day: string;
  readonly time: string;
  readonly region: string;
  readonly note: string;
  readonly routeId: string | null;
  readonly segments: readonly TrailSegment[];
}

export interface TrailDraftErrors {
  name?: string;
  day?: string;
  time?: string;
  track?: string;
}

@Injectable({ providedIn: 'root' })
export class TrailDraftService {
  empty(today: string): TrailDraft {
    return { name: '', day: today, time: '', region: '', note: '', routeId: null, segments: [] };
  }

  ofTrip(trip: Trip, points: readonly TrackPoint[]): TrailDraft {
    return {
      name: trip.name,
      day: trip.day,
      time: this.hours(trip.durationSeconds),
      region: '',
      note: trip.note,
      routeId: trip.routeId,
      segments: points.length ? [{ key: LOADED, points, pending: false }] : [],
    };
  }

  ofRoute(route: Route, points: readonly TrackPoint[]): TrailDraft {
    return {
      name: route.name,
      day: '',
      time: this.hours(route.estimatedSeconds),
      region: route.region,
      note: route.note,
      routeId: null,
      segments: points.length ? [{ key: LOADED, points, pending: false }] : [],
    };
  }

  alongRoute(route: Route, points: readonly TrackPoint[], today: string): TrailDraft {
    return {
      ...this.empty(today),
      name: route.name,
      time: this.hours(route.estimatedSeconds),
      routeId: route.id,
      segments: [{ key: LOADED, points, pending: false }],
    };
  }

  pointsOf(draft: TrailDraft): readonly TrackPoint[] {
    return draft.segments.flatMap((segment) => segment.points);
  }

  pendingCount(draft: TrailDraft): number {
    return draft.segments.filter((segment) => segment.pending).length;
  }

  lastPoint(draft: TrailDraft): TrackPoint | null {
    return this.pointsOf(draft).at(-1) ?? null;
  }

  withSegment(draft: TrailDraft, points: readonly TrackPoint[]): TrailDraft {
    const segment = { key: crypto.randomUUID(), points, pending: false };
    return { ...draft, segments: [...draft.segments, segment], routeId: null };
  }

  withPendingSegment(draft: TrailDraft, part: TrailPart): TrailDraft {
    const segment = { ...part, pending: true };
    return { ...draft, segments: [...draft.segments, segment], routeId: null };
  }

  withRoutedSegment(draft: TrailDraft, part: TrailPart): TrailDraft {
    const segments = draft.segments.map((segment) =>
      segment.key === part.key ? { ...part, pending: false } : segment,
    );
    return { ...draft, segments };
  }

  withoutLastSegment(draft: TrailDraft): TrailDraft {
    return { ...draft, segments: draft.segments.slice(0, -1), routeId: null };
  }

  cleared(draft: TrailDraft): TrailDraft {
    return { ...draft, segments: [], routeId: null };
  }

  errorsOf(draft: TrailDraft, mode: TrailMode): TrailDraftErrors {
    const errors: TrailDraftErrors = {};
    if (!draft.name.trim()) {
      errors.name = 'sport.trail.errors.name';
    }
    if (mode === 'trip' && !draft.day) {
      errors.day = 'sport.trail.errors.day';
    }
    if (draft.time.trim() && this.readHours(draft.time) === null) {
      errors.time = 'sport.trail.errors.time';
    }
    if (this.pointsOf(draft).length < 2) {
      errors.track = 'sport.trail.errors.track';
    }
    return errors;
  }

  secondsOf(draft: TrailDraft): number | null {
    return this.readHours(draft.time);
  }

  tripPlanOf(draft: TrailDraft, kind: TrailKind): TripPlan {
    return {
      kind,
      name: draft.name.trim(),
      day: draft.day,
      durationSeconds: this.readHours(draft.time),
      note: draft.note.trim(),
      routeId: draft.routeId,
    };
  }

  routePlanOf(draft: TrailDraft, kind: TrailKind): RoutePlan {
    return {
      kind,
      name: draft.name.trim(),
      region: draft.region.trim(),
      estimatedSeconds: this.readHours(draft.time),
      note: draft.note.trim(),
    };
  }

  readHours(text: string): number | null {
    const typed = text.trim();
    const parts = HOURS_AND_MINUTES.exec(typed);
    const seconds = parts
      ? Number(parts[1]) * HOUR + Number(parts[2]) * MINUTE
      : MINUTES.test(typed)
        ? Number(typed) * MINUTE
        : null;
    return seconds !== null && seconds > 0 && seconds <= LONGEST_SECONDS ? seconds : null;
  }

  hours(seconds: number | null): string {
    if (seconds === null) {
      return '';
    }
    const minutes = Math.round(seconds / MINUTE);
    return `${Math.floor(minutes / MINUTE)}:${String(minutes % MINUTE).padStart(2, '0')}`;
  }
}
