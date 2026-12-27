import { Injectable, inject } from '@angular/core';
import { Waypoint } from '../data/sport-models';
import { TrailGeometryService } from '../trail/trail-geometry.service';

const METRES_IN_MILE = 1852;
const RADIANS = Math.PI / 180;
const FULL_CIRCLE = 360;

export interface SailingLeg {
  readonly from: number;
  readonly to: number;
  readonly miles: number;
  readonly course: number;
}

@Injectable({ providedIn: 'root' })
export class SailingGeometryService {
  private readonly trailGeometryService = inject(TrailGeometryService);

  miles(waypoints: readonly Waypoint[]): number {
    return this.legs(waypoints).reduce((sum, leg) => sum + leg.miles, 0);
  }

  legs(waypoints: readonly Waypoint[]): readonly SailingLeg[] {
    return waypoints.slice(1).map((point, index) => {
      const start = waypoints[index];
      return {
        from: index,
        to: index + 1,
        miles: this.milesBetween(start, point),
        course: this.courseBetween(start, point),
      };
    });
  }

  knots(miles: number, hours: number | null): number | null {
    return hours ? miles / hours : null;
  }

  private milesBetween(from: Waypoint, to: Waypoint): number {
    const metres = this.trailGeometryService.metresBetween(
      { latitude: from.latitude, longitude: from.longitude, elevation: null },
      { latitude: to.latitude, longitude: to.longitude, elevation: null },
    );
    return metres / METRES_IN_MILE;
  }

  private courseBetween(from: Waypoint, to: Waypoint): number {
    const longitudeChange = (to.longitude - from.longitude) * RADIANS;
    const east = Math.sin(longitudeChange) * Math.cos(to.latitude * RADIANS);
    const north =
      Math.cos(from.latitude * RADIANS) * Math.sin(to.latitude * RADIANS) -
      Math.sin(from.latitude * RADIANS) *
        Math.cos(to.latitude * RADIANS) *
        Math.cos(longitudeChange);
    const degrees = Math.atan2(east, north) / RADIANS;
    return Math.round(degrees + FULL_CIRCLE) % FULL_CIRCLE;
  }
}
