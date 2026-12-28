import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  effect,
  inject,
  input,
  output,
  viewChild,
} from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import {
  DragEndEvent,
  LayerGroup,
  LeafletMouseEvent,
  Map as LeafletMap,
  Marker,
  control,
  divIcon,
  latLngBounds,
  layerGroup,
  map as leafletMap,
  marker,
  polyline,
  tileLayer,
} from 'leaflet';
import { MapLayer, MapSettings, Waypoint } from '../data/sport-models';
import { MapPick } from '../trail/trail-map';

export interface WaypointMove {
  readonly index: number;
  readonly to: MapPick;
}

const CENTRE: [number, number] = [54.6, 18.6];
const ZOOM = 9;
const FIT_PADDING: [number, number] = [32, 32];
const MARKER_SIZE = 26;

@Component({
  selector: 'app-sea-map',
  template: `<div #area class="trail-map-area" data-testid="sea-map"></div>`,
  host: { class: 'trail-map' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SeaMap {
  private readonly translocoService = inject(TranslocoService);
  private readonly area = viewChild.required<ElementRef<HTMLElement>>('area');

  readonly settings = input.required<MapSettings>();
  readonly cruiseId = input.required<string>();
  readonly waypoints = input.required<readonly Waypoint[]>();
  readonly planned = input(false);
  readonly picked = output<MapPick>();
  readonly moved = output<WaypointMove>();

  private shownMap: LeafletMap | null = null;
  private readonly drawn: LayerGroup = layerGroup();
  private fittedTo = '';

  constructor() {
    afterNextRender(() => this.create());
    effect(() => {
      const waypoints = this.waypoints();
      const planned = this.planned();
      const cruiseId = this.cruiseId();
      if (this.shownMap) {
        this.draw(waypoints, planned, cruiseId);
      }
    });
    inject(DestroyRef).onDestroy(() => this.shownMap?.remove());
  }

  private create(): void {
    const settings = this.settings();
    const street = this.tilesOf(settings.street);
    const seaMarks = this.tilesOf(settings.seaMarks);
    const shown = leafletMap(this.area().nativeElement, {
      center: CENTRE,
      zoom: ZOOM,
      layers: [street, seaMarks],
    });
    control
      .layers(
        { [this.translocoService.translate('sport.trail.map.street')]: street },
        { [this.translocoService.translate('sport.sailing.seaMarks')]: seaMarks },
        { position: 'topright' },
      )
      .addTo(shown);
    control.scale({ imperial: false, position: 'bottomleft' }).addTo(shown);
    shown.on('click', (event: LeafletMouseEvent) =>
      this.picked.emit({ latitude: event.latlng.lat, longitude: event.latlng.lng }),
    );
    this.drawn.addTo(shown);
    this.shownMap = shown;
    this.draw(this.waypoints(), this.planned(), this.cruiseId());
  }

  private tilesOf(layer: MapLayer) {
    return tileLayer(layer.address, { attribution: layer.attribution, maxZoom: layer.maxZoom });
  }

  private draw(waypoints: readonly Waypoint[], planned: boolean, cruiseId: string): void {
    const shown = this.shownMap;
    if (!shown) {
      return;
    }
    this.drawn.clearLayers();
    const line = polyline(
      waypoints.map((point) => [point.latitude, point.longitude]),
      { className: `sea-line${planned ? ' planned' : ''}`, weight: 3, interactive: false },
    );
    line.addTo(this.drawn);
    waypoints.forEach((point, index) => {
      const last = index === waypoints.length - 1 && waypoints.length > 1;
      this.markerOf(point, index, last).addTo(this.drawn);
    });
    this.fit(shown, waypoints, cruiseId);
  }

  private markerOf(point: Waypoint, index: number, last: boolean): Marker {
    const icon = divIcon({
      className: `sea-point${last ? ' last' : ''}`,
      html: `<span>${index + 1}</span>`,
      iconSize: [MARKER_SIZE, MARKER_SIZE],
    });
    const shown = marker([point.latitude, point.longitude], {
      icon,
      draggable: true,
      keyboard: false,
      bubblingMouseEvents: false,
    });
    if (point.name) {
      shown.bindTooltip(point.name, { direction: 'top', offset: [0, -MARKER_SIZE / 2] });
    }
    shown.on('dragend', (event: DragEndEvent) => {
      const position = (event.target as Marker).getLatLng();
      this.moved.emit({ index, to: { latitude: position.lat, longitude: position.lng } });
    });
    return shown;
  }

  private fit(shown: LeafletMap, waypoints: readonly Waypoint[], cruiseId: string): void {
    if (this.fittedTo === cruiseId) {
      return;
    }
    this.fittedTo = cruiseId;
    if (!waypoints.length) {
      return;
    }
    if (waypoints.length === 1) {
      shown.setView([waypoints[0].latitude, waypoints[0].longitude], ZOOM, { animate: false });
      return;
    }
    const area = latLngBounds(waypoints.map((point) => [point.latitude, point.longitude]));
    shown.fitBounds(area, { animate: false, padding: FIT_PADDING });
  }
}
