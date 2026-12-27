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
  CircleMarker,
  LatLngBounds,
  LayerGroup,
  LeafletMouseEvent,
  Map as LeafletMap,
  Polyline,
  TileLayer,
  circleMarker,
  control,
  latLngBounds,
  layerGroup,
  map as leafletMap,
  polyline,
  tileLayer,
} from 'leaflet';
import { MapLayer, MapSettings, TrackBounds, TrackPoint } from '../data/sport-models';
import { TrailKindLook } from './trail-kind';

export interface TrailMapLine {
  readonly id: string;
  readonly name: string;
  readonly points: readonly TrackPoint[];
  readonly chosen: boolean;
  readonly pending?: boolean;
}

export interface MapPick {
  readonly latitude: number;
  readonly longitude: number;
}

const FIT_PADDING: [number, number] = [24, 24];

@Component({
  selector: 'app-trail-map',
  template: `<div #area class="trail-map-area" [attr.data-testid]="testId()"></div>`,
  host: { class: 'trail-map', '[class.dimmed]': 'dimmed()' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TrailMap {
  private readonly translocoService = inject(TranslocoService);
  private readonly area = viewChild.required<ElementRef<HTMLElement>>('area');

  readonly look = input.required<TrailKindLook>();
  readonly settings = input.required<MapSettings>();
  readonly lines = input<readonly TrailMapLine[]>([]);
  readonly bounds = input<TrackBounds | null>(null);
  readonly ends = input(false);
  readonly dimmed = input(false);
  readonly follow = input(true);
  readonly testId = input('trail-map');
  readonly picked = output<MapPick>();
  readonly lineChosen = output<string>();

  private shownMap: LeafletMap | null = null;
  private readonly drawn: LayerGroup = layerGroup();
  private fittedTo = '';

  constructor() {
    afterNextRender(() => this.create());
    effect(() => {
      const lines = this.lines();
      const bounds = this.bounds();
      if (this.shownMap) {
        this.draw(lines, bounds);
      }
    });
    inject(DestroyRef).onDestroy(() => this.shownMap?.remove());
  }

  private create(): void {
    const look = this.look();
    const settings = this.settings();
    const street = this.tilesOf(settings.street);
    const topographic = this.tilesOf(settings.topographic);
    const trails = this.tilesOf(
      look.kind === 'HIKE' ? settings.hikingTrails : settings.cyclingTrails,
    );
    const base = look.baseLayer === 'street' ? street : topographic;
    const shown = leafletMap(this.area().nativeElement, {
      center: [look.centre[0], look.centre[1]],
      zoom: look.zoom,
      layers: look.trailsShown ? [base, trails] : [base],
    });
    const name = (key: string): string => this.translocoService.translate(key);
    control
      .layers(
        {
          [name('sport.trail.map.street')]: street,
          [name('sport.trail.map.topographic')]: topographic,
        },
        {
          [name(
            look.kind === 'HIKE' ? 'sport.trail.map.hikingTrails' : 'sport.trail.map.cyclingTrails',
          )]: trails,
        },
        { position: 'topright' },
      )
      .addTo(shown);
    control.scale({ imperial: false, position: 'bottomleft' }).addTo(shown);
    shown.on('click', (event: LeafletMouseEvent) =>
      this.picked.emit({ latitude: event.latlng.lat, longitude: event.latlng.lng }),
    );
    this.drawn.addTo(shown);
    this.shownMap = shown;
    this.draw(this.lines(), this.bounds());
  }

  private tilesOf(layer: MapLayer): TileLayer {
    return tileLayer(layer.address, { attribution: layer.attribution, maxZoom: layer.maxZoom });
  }

  private draw(lines: readonly TrailMapLine[], bounds: TrackBounds | null): void {
    const shown = this.shownMap;
    if (!shown) {
      return;
    }
    this.drawn.clearLayers();
    const kindClass = this.look().texts;
    lines.forEach((line) => this.pathOf(line, kindClass).addTo(this.drawn));
    const points = lines.flatMap((line) => line.points);
    if (this.ends() && points.length) {
      this.endsOf(points, kindClass).forEach((end) => end.addTo(this.drawn));
    }
    this.fit(shown, lines, bounds);
  }

  private pathOf(line: TrailMapLine, kindClass: string): Polyline {
    const path = polyline(
      line.points.map((point) => [point.latitude, point.longitude]),
      {
        className: `trail-line ${kindClass}${line.chosen ? ' chosen' : ''}${line.pending ? ' pending' : ''}`,
        weight: line.chosen ? 5 : 4,
        bubblingMouseEvents: false,
      },
    );
    if (line.name) {
      path.bindTooltip(line.name, { sticky: true });
    }
    path.on('click', () => this.lineChosen.emit(line.id));
    return path;
  }

  private endsOf(points: readonly TrackPoint[], kindClass: string): readonly CircleMarker[] {
    const first = points[0];
    const final = points[points.length - 1];
    const start = circleMarker([first.latitude, first.longitude], {
      radius: 7,
      className: `trail-start ${kindClass}`,
      interactive: false,
    });
    const finish = circleMarker([final.latitude, final.longitude], {
      radius: 7,
      className: `trail-finish ${kindClass}`,
      interactive: false,
    });
    return points.length > 1 ? [start, finish] : [start];
  }

  private fit(shown: LeafletMap, lines: readonly TrailMapLine[], bounds: TrackBounds | null): void {
    const area = bounds ? this.areaOf(bounds) : this.areaOfLines(lines);
    const key = area?.toBBoxString() ?? '';
    const settled = !this.follow() && this.fittedTo !== '';
    if (!area || key === this.fittedTo || settled) {
      return;
    }
    this.fittedTo = key;
    shown.fitBounds(area, { animate: false, padding: FIT_PADDING });
  }

  private areaOf(bounds: TrackBounds): LatLngBounds {
    return latLngBounds([bounds.south, bounds.west], [bounds.north, bounds.east]);
  }

  private areaOfLines(lines: readonly TrailMapLine[]): LatLngBounds | null {
    const points = lines.flatMap((line) => line.points);
    if (points.length < 2) {
      return null;
    }
    return latLngBounds(points.map((point) => [point.latitude, point.longitude]));
  }
}
