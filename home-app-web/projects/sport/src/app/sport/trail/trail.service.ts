import { Injectable, inject, signal } from '@angular/core';
import { Observable, concat, forkJoin, last, map, of, switchMap, tap } from 'rxjs';
import { SportApiService } from '../data/sport-api.service';
import {
  InTrash,
  MapSettings,
  Route,
  RoutePlan,
  TrackPoint,
  TrailKind,
  TrashedTrail,
  Trip,
  TripPlan,
} from '../data/sport-models';

export interface TrailLine {
  readonly trackId: string | null;
  readonly points: readonly TrackPoint[];
}

@Injectable({ providedIn: 'root' })
export class TrailService {
  private readonly sportApiService = inject(SportApiService);
  private readonly allRoutes = signal<readonly Route[]>([]);
  private readonly allTrips = signal<readonly Trip[]>([]);
  private readonly routesInTrash = signal<readonly InTrash<TrashedTrail>[]>([]);
  private readonly tripsInTrash = signal<readonly InTrash<TrashedTrail>[]>([]);
  private readonly settings = signal<MapSettings | null>(null);
  private readonly knownPoints = new Map<string, readonly TrackPoint[]>();

  readonly routes = this.allRoutes.asReadonly();
  readonly trips = this.allTrips.asReadonly();
  readonly routeTrash = this.routesInTrash.asReadonly();
  readonly tripTrash = this.tripsInTrash.asReadonly();
  readonly mapSettings = this.settings.asReadonly();

  refresh(): Observable<unknown> {
    const lists = forkJoin([
      this.sportApiService.routes(),
      this.sportApiService.trips(),
      this.sportApiService.routeTrash(),
      this.sportApiService.tripTrash(),
      this.settings() ? of(this.settings()) : this.sportApiService.mapSettings(),
    ]);
    return lists.pipe(
      tap(([routes, trips, routeTrash, tripTrash, settings]) => {
        this.allRoutes.set(routes);
        this.allTrips.set(trips);
        this.routesInTrash.set(routeTrash);
        this.tripsInTrash.set(tripTrash);
        this.settings.set(settings);
      }),
    );
  }

  routesOf(kind: TrailKind): readonly Route[] {
    return this.routes().filter((route) => route.kind === kind);
  }

  tripsOf(kind: TrailKind): readonly Trip[] {
    return this.trips().filter((trip) => trip.kind === kind);
  }

  routeOf(id: string | null): Route | undefined {
    return this.routes().find((route) => route.id === id);
  }

  tripOf(id: string | null): Trip | undefined {
    return this.trips().find((trip) => trip.id === id);
  }

  points(trackId: string): Observable<readonly TrackPoint[]> {
    const known = this.knownPoints.get(trackId);
    if (known) {
      return of(known);
    }
    const loaded = this.sportApiService.trackPoints(trackId);
    return loaded.pipe(tap((points) => this.knownPoints.set(trackId, points)));
  }

  saveTrip(id: string, plan: TripPlan, line: TrailLine): Observable<unknown> {
    const stored = this.stored(line);
    const saved = stored.pipe(
      switchMap((trackId) => this.sportApiService.putTrip(id, plan, trackId)),
    );
    return saved.pipe(switchMap(() => this.refresh()));
  }

  saveRoute(id: string, plan: RoutePlan, line: TrailLine): Observable<unknown> {
    const stored = this.stored(line);
    const saved = stored.pipe(
      switchMap((trackId) => this.sportApiService.putRoute(id, plan, trackId)),
    );
    return saved.pipe(switchMap(() => this.refresh()));
  }

  moveToTrash(kind: 'route' | 'trip', id: string): Observable<unknown> {
    const moved = this.sportApiService.moveToTrash(kind, id);
    return moved.pipe(switchMap(() => this.refresh()));
  }

  restore(kind: 'route' | 'trip', id: string): Observable<unknown> {
    const restored = this.sportApiService.restore(kind, id);
    return restored.pipe(switchMap(() => this.refresh()));
  }

  emptyTrash(): Observable<unknown> {
    const emptied = concat(
      this.sportApiService.emptyTrash('trip'),
      this.sportApiService.emptyTrash('route'),
    );
    return emptied.pipe(
      last(null, null),
      switchMap(() => this.refresh()),
    );
  }

  private stored(line: TrailLine): Observable<string> {
    if (line.trackId) {
      return of(line.trackId);
    }
    const trackId = crypto.randomUUID();
    const track = this.sportApiService.putTrack(trackId, line.points);
    return track.pipe(
      tap(() => this.knownPoints.delete(trackId)),
      map(() => trackId),
    );
  }
}
