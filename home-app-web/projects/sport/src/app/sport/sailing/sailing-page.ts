import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { ClockService, ConfirmService, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Cruise, WindDirection, Waypoint } from '../data/sport-models';
import { SportDialogService } from '../shared/sport-dialog.service';
import { SportSavingService } from '../shared/sport-saving.service';
import { MapPick } from '../trail/trail-map';
import { TrailService } from '../trail/trail.service';
import { CruiseStatsService } from './cruise-stats.service';
import { SailingGeometryService } from './sailing-geometry.service';
import { SailingService } from './sailing.service';
import { SeaMap, WaypointMove } from './sea-map';

const DEFAULT_WIND_PLACE: Waypoint = { latitude: 54.5, longitude: 18.6, name: '' };
const COORDINATE_PLACES = 5;
const DIRECTION_DEGREES: Readonly<Record<WindDirection, number>> = {
  N: 0,
  NE: 45,
  E: 90,
  SE: 135,
  S: 180,
  SW: 225,
  W: 270,
  NW: 315,
};

@Component({
  selector: 'app-sailing-page',
  imports: [SeaMap, TranslocoDirective],
  templateUrl: './sailing-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SailingPage {
  private readonly sailingService = inject(SailingService);
  private readonly trailService = inject(TrailService);
  private readonly clockService = inject(ClockService);
  private readonly confirmService = inject(ConfirmService);
  private readonly sailingGeometryService = inject(SailingGeometryService);
  private readonly cruiseStatsService = inject(CruiseStatsService);
  protected readonly sportSavingService = inject(SportSavingService);
  protected readonly sportDialogService = inject(SportDialogService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly settings = this.trailService.mapSettings;
  protected readonly cruises = this.sailingService.cruises;
  private readonly today = this.clockService.today();
  protected readonly summary = computed(() =>
    this.cruiseStatsService.summaryOf(this.cruises(), this.today),
  );
  protected readonly chosen = computed<Cruise | null>(() =>
    this.cruiseStatsService.chosen(this.cruises(), this.sailingService.chosen(), this.today),
  );
  protected readonly state = computed(() => {
    const cruise = this.chosen();
    return cruise ? this.cruiseStatsService.stateOf(cruise, this.today) : null;
  });
  protected readonly legs = computed(() =>
    this.sailingGeometryService.legs(this.chosen()?.waypoints ?? []),
  );
  protected readonly miles = computed(() => this.legs().reduce((sum, leg) => sum + leg.miles, 0));
  protected readonly knots = computed(() =>
    this.sailingGeometryService.knots(this.miles(), this.chosen()?.hours ?? null),
  );
  protected readonly windAddress = computed(() => {
    const place = this.chosen()?.waypoints[0] ?? DEFAULT_WIND_PLACE;
    const address = this.settings()?.windAddress ?? '';
    return address
      .replaceAll('{latitude}', place.latitude.toFixed(2))
      .replaceAll('{longitude}', place.longitude.toFixed(2));
  });

  protected isDone(cruise: Cruise): boolean {
    return this.cruiseStatsService.stateOf(cruise, this.today).kind === 'done';
  }

  protected choose(id: string): void {
    this.sailingService.choose(id);
  }

  protected oneDecimal(value: number): string {
    return this.localFormatService.number(value, 1);
  }

  protected period(cruise: Cruise): string {
    const from = this.localFormatService.shortDate(cruise.from);
    return cruise.to === cruise.from
      ? from
      : `${from} – ${this.localFormatService.shortDate(cruise.to)}`;
  }

  protected arrowOf(direction: WindDirection): string {
    return `rotate(${DIRECTION_DEGREES[direction] + 180}deg)`;
  }

  protected entryTime(at: string): string {
    return `${this.localFormatService.shortDate(at.slice(0, 10))} ${at.slice(11, 16)}`;
  }

  protected addPoint(cruise: Cruise, pick: MapPick): void {
    const point = { ...this.rounded(pick), name: '' };
    this.saveWaypoints(cruise, [...cruise.waypoints, point]);
  }

  protected movePoint(cruise: Cruise, move: WaypointMove): void {
    const waypoints = cruise.waypoints.map((point, index) =>
      index === move.index ? { ...point, ...this.rounded(move.to) } : point,
    );
    this.saveWaypoints(cruise, waypoints);
  }

  protected renamePoint(cruise: Cruise, place: number, event: Event): void {
    const name = (event.target as HTMLInputElement).value.trim();
    if (name === cruise.waypoints[place].name) {
      return;
    }
    const waypoints = cruise.waypoints.map((point, index) =>
      index === place ? { ...point, name } : point,
    );
    this.saveWaypoints(cruise, waypoints);
  }

  protected askToRemovePoint(cruise: Cruise, place: number): void {
    this.confirmService.ask({
      titleKey: 'sport.sailing.removePoint.title',
      textKey: 'sport.sailing.removePoint.text',
      params: { number: place + 1 },
      cancelKey: 'app.cancel',
      confirmKey: 'sport.sailing.removePoint.ok',
      danger: true,
      onConfirm: () =>
        this.saveWaypoints(
          cruise,
          cruise.waypoints.filter((_, index) => index !== place),
        ),
    });
  }

  private saveWaypoints(cruise: Cruise, waypoints: readonly Waypoint[]): void {
    const saving = this.sailingService.changeWaypoints(cruise.id, waypoints);
    this.sportSavingService.save(saving, () => undefined);
  }

  private rounded(pick: MapPick): MapPick {
    return {
      latitude: Number(pick.latitude.toFixed(COORDINATE_PLACES)),
      longitude: Number(pick.longitude.toFixed(COORDINATE_PLACES)),
    };
  }
}
