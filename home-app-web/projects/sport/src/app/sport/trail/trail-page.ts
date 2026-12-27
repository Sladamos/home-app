import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  signal,
  untracked,
} from '@angular/core';
import { ActivatedRoute } from '@angular/router';
import { ClockService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { TrackPoint, TrailKind, Trip } from '../data/sport-models';
import { ChartSeries } from '../shared/chart-models';
import { LineChart } from '../shared/line-chart';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportTextService } from '../shared/sport-text.service';
import { TrailDraftService } from './trail-draft.service';
import { TrailGeometryService } from './trail-geometry.service';
import { TRAIL_LOOKS } from './trail-kind';
import { TrailMap, TrailMapLine } from './trail-map';
import { TrailShape } from './trail-shape';
import { TrailStatsService } from './trail-stats.service';
import { TrailService } from './trail.service';

type TrailTab = 'trips' | 'routes';
const PROFILE_STEP_METRES = 50;

@Component({
  selector: 'app-trail-page',
  imports: [LineChart, TrailMap, TrailShape, TranslocoDirective],
  templateUrl: './trail-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TrailPage {
  private readonly activatedRoute = inject(ActivatedRoute);
  private readonly trailService = inject(TrailService);
  private readonly trailGeometryService = inject(TrailGeometryService);
  private readonly translocoService = inject(TranslocoService);
  private readonly clockService = inject(ClockService);
  protected readonly trailStatsService = inject(TrailStatsService);
  protected readonly trailDraftService = inject(TrailDraftService);
  protected readonly sportDialogService = inject(SportDialogService);
  protected readonly sportTextService = inject(SportTextService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly kind = this.activatedRoute.snapshot.data['trailKind'] as TrailKind;
  protected readonly look = TRAIL_LOOKS[this.kind];
  protected readonly texts = this.look.textKeys;
  protected readonly year = this.clockService.today().slice(0, 4);
  protected readonly settings = this.trailService.mapSettings;
  protected readonly tab = signal<TrailTab>('trips');
  protected readonly region = signal<string | null>(null);
  private readonly chosenId = signal<string | null>(null);
  private readonly loadedPoints = signal<ReadonlyMap<string, readonly TrackPoint[]>>(new Map());

  protected readonly trips = computed(() => this.trailService.tripsOf(this.kind));
  protected readonly routes = computed(() => this.trailService.routesOf(this.kind));
  protected readonly ofYear = computed(() =>
    this.trailStatsService.ofYear(this.trips(), this.year),
  );
  protected readonly highest = computed(() => this.trailStatsService.highest(this.trips()));
  protected readonly longest = computed(() => this.trailStatsService.longest(this.trips()));
  protected readonly chosen = computed<Trip | null>(
    () => this.trips().find((trip) => trip.id === this.chosenId()) ?? this.trips()[0] ?? null,
  );
  protected readonly chosenPoints = computed(() => {
    const trip = this.chosen();
    return trip ? (this.loadedPoints().get(trip.track.id) ?? []) : [];
  });
  protected readonly chosenLines = computed<readonly TrailMapLine[]>(() => {
    const trip = this.chosen();
    const points = this.chosenPoints();
    return trip && points.length ? [{ id: trip.id, name: '', points, chosen: true }] : [];
  });
  protected readonly chosenProfile = computed<readonly ChartSeries[]>(() => {
    const marks = this.trailGeometryService.profile(this.chosenPoints(), PROFILE_STEP_METRES);
    const points = marks.map((mark) => ({
      x: mark.kilometres,
      y: mark.elevation,
      label: `${this.kilometres(mark.kilometres * 1000)}: ${this.heightLabel(mark.elevation)}`,
    }));
    const name = this.translocoService.translate('sport.trail.profile');
    return points.length > 1 ? [{ name, colour: this.look.colour, points, dots: false }] : [];
  });
  protected readonly regions = computed(() => this.trailStatsService.regions(this.routes()));
  protected readonly shownRoutes = computed(() => {
    const region = this.region();
    return region ? this.routes().filter((route) => route.region === region) : this.routes();
  });
  protected readonly doneCount = computed(
    () =>
      this.shownRoutes().filter((route) => this.trailStatsService.done(route, this.trips()).times)
        .length,
  );
  protected readonly routeLines = computed<readonly TrailMapLine[]>(() =>
    this.shownRoutes().map((route) => ({
      id: route.id,
      name: route.name,
      points: this.loadedPoints().get(route.track.id) ?? [],
      chosen: false,
    })),
  );

  protected readonly heightLabel = (value: number): string =>
    this.translocoService.translate('sport.trail.metres', { count: Math.round(value) });
  protected readonly distanceLabel = (value: number): string => this.kilometres(value * 1000);

  constructor() {
    effect(() => {
      const trip = this.chosen();
      if (trip) {
        untracked(() => this.loadPoints(trip.track.id));
      }
    });
    effect(() => {
      if (this.tab() === 'routes') {
        const routes = this.shownRoutes();
        untracked(() => routes.forEach((route) => this.loadPoints(route.track.id)));
      }
    });
  }

  protected choose(trip: Trip): void {
    this.chosenId.set(trip.id);
  }

  protected isChosen(trip: Trip): boolean {
    return this.chosen()?.id === trip.id;
  }

  protected pointsOf(trackId: string): readonly TrackPoint[] {
    return this.loadedPoints().get(trackId) ?? [];
  }

  protected kilometres(metres: number): string {
    return this.translocoService.translate('sport.trail.kilometres', {
      distance: this.sportTextService.kilometres(metres),
    });
  }

  protected metres(metres: number): string {
    return this.translocoService.translate('sport.trail.metres', {
      count: this.sportTextService.whole(metres),
    });
  }

  protected hours(seconds: number): string {
    return this.trailDraftService.hours(seconds);
  }

  protected speed(trip: Trip): string {
    const speed = this.trailStatsService.speedOf(trip);
    return speed === null ? '–' : this.sportTextService.kilometres(speed * 1000);
  }

  private loadPoints(trackId: string): void {
    if (this.loadedPoints().has(trackId)) {
      return;
    }
    this.trailService.points(trackId).subscribe({
      next: (points) =>
        this.loadedPoints.update((loaded) => new Map([...loaded, [trackId, points]])),
      error: () => undefined,
    });
  }
}
