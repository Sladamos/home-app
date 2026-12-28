import { Injectable } from '@angular/core';
import { TrackPoint } from '../data/sport-models';

const EARTH_RADIUS_METRES = 6_371_000;
const RADIANS = Math.PI / 180;

export interface TrailMeasures {
  readonly distance: number;
  readonly climb: number;
  readonly descent: number;
  readonly highest: number | null;
}

export interface ProfilePoint {
  readonly kilometres: number;
  readonly elevation: number;
}

@Injectable({ providedIn: 'root' })
export class TrailGeometryService {
  metresBetween(from: TrackPoint, to: TrackPoint): number {
    const latitudeChange = (to.latitude - from.latitude) * RADIANS;
    const longitudeChange = (to.longitude - from.longitude) * RADIANS;
    const haversine =
      Math.sin(latitudeChange / 2) ** 2 +
      Math.cos(from.latitude * RADIANS) *
        Math.cos(to.latitude * RADIANS) *
        Math.sin(longitudeChange / 2) ** 2;
    return 2 * EARTH_RADIUS_METRES * Math.asin(Math.sqrt(haversine));
  }

  measures(points: readonly TrackPoint[]): TrailMeasures {
    let distance = 0;
    let climb = 0;
    let descent = 0;
    for (let index = 1; index < points.length; index++) {
      const previous = points[index - 1];
      const current = points[index];
      distance += this.metresBetween(previous, current);
      if (previous.elevation !== null && current.elevation !== null) {
        const change = current.elevation - previous.elevation;
        climb += Math.max(change, 0);
        descent += Math.max(-change, 0);
      }
    }
    const heights = points.flatMap((point) => (point.elevation === null ? [] : [point.elevation]));
    return {
      distance: Math.round(distance),
      climb: Math.round(climb),
      descent: Math.round(descent),
      highest: heights.length ? Math.round(Math.max(...heights)) : null,
    };
  }

  straightLine(from: TrackPoint, to: TrackPoint, stepMetres: number): readonly TrackPoint[] {
    const steps = Math.max(1, Math.ceil(this.metresBetween(from, to) / stepMetres));
    return Array.from({ length: steps }, (_, index) => {
      const share = (index + 1) / steps;
      return {
        latitude: from.latitude + (to.latitude - from.latitude) * share,
        longitude: from.longitude + (to.longitude - from.longitude) * share,
        elevation: index + 1 === steps ? to.elevation : null,
      };
    });
  }

  profile(points: readonly TrackPoint[], stepMetres: number): readonly ProfilePoint[] {
    const profile: ProfilePoint[] = [];
    let travelled = 0;
    let nextMark = 0;
    points.forEach((point, index) => {
      if (index > 0) {
        travelled += this.metresBetween(points[index - 1], point);
      }
      const isLast = index === points.length - 1;
      if (point.elevation !== null && (travelled >= nextMark || isLast)) {
        profile.push({ kilometres: travelled / 1000, elevation: point.elevation });
        nextMark = travelled + stepMetres;
      }
    });
    return profile;
  }

  sample(points: readonly TrackPoint[], most: number): readonly TrackPoint[] {
    if (points.length <= most) {
      return points;
    }
    const last = points.length - 1;
    return Array.from(
      { length: most },
      (_, index) => points[Math.round((index * last) / (most - 1))],
    );
  }
}
