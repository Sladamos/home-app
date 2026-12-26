import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { ChartPoint, ChartSeries, ChartTick } from './chart-models';
import { ChartScaleService } from './chart-scale.service';

const START_WIDTH = 640;
const NARROWEST = 280;
const HEIGHT = 240;
const LEFT = 52;
const RIGHT = 28;
const TOP = 12;
const BOTTOM = 28;
const X_LABELS = 6;
const TIP_EDGE = 12;

interface DrawnSeries {
  readonly name: string;
  readonly colour: string;
  readonly path: string;
  readonly dots: readonly { readonly x: number; readonly y: number }[];
}

interface Hover {
  readonly x: number;
  readonly left: number;
  readonly lines: readonly {
    readonly name: string;
    readonly colour: string;
    readonly label: string;
  }[];
}

@Component({
  selector: 'app-line-chart',
  template: `
    <div class="chart">
      @if (series().length > 1) {
        <div class="legend">
          @for (line of drawn(); track line.name) {
            <span [style.--c]="line.colour">{{ line.name }}</span>
          }
        </div>
      }
      <svg
        [attr.viewBox]="viewBox()"
        role="img"
        [attr.aria-label]="title()"
        (pointermove)="point($event)"
        (pointerleave)="hover.set(null)"
      >
        @for (tick of yTicks(); track tick.value) {
          <line
            class="grid"
            [attr.x1]="left"
            [attr.x2]="right()"
            [attr.y1]="tick.position"
            [attr.y2]="tick.position"
          />
          <text class="axis" text-anchor="end" [attr.x]="left - 8" [attr.y]="tick.position + 4">
            {{ tick.label }}
          </text>
        }
        @for (tick of xTicks(); track tick.value) {
          <text class="axis" text-anchor="middle" [attr.x]="tick.position" [attr.y]="height - 8">
            {{ tick.label }}
          </text>
        }
        @if (hover(); as shown) {
          <line
            class="cross"
            [attr.x1]="shown.x"
            [attr.x2]="shown.x"
            [attr.y1]="top"
            [attr.y2]="bottom"
          />
        }
        @for (line of drawn(); track line.name) {
          <path class="line" [attr.d]="line.path" [style.stroke]="line.colour" />
          @for (dot of line.dots; track $index) {
            <circle
              class="dot"
              r="4"
              [attr.cx]="dot.x"
              [attr.cy]="dot.y"
              [style.fill]="line.colour"
            />
          }
        }
      </svg>
      @if (hover(); as shown) {
        <div class="tip" role="status" [style.left.%]="shown.left">
          @for (line of shown.lines; track line.name) {
            <span [style.--c]="line.colour">{{ line.label }}</span>
          }
        </div>
      }
    </div>
  `,
  host: { class: 'chart-host' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class LineChart {
  private readonly chartScaleService = inject(ChartScaleService);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly destroyRef = inject(DestroyRef);

  readonly title = input.required<string>();
  readonly series = input.required<readonly ChartSeries[]>();
  readonly yLabel = input.required<(value: number) => string>();
  readonly xLabel = input.required<(value: number) => string>();

  protected readonly width = signal(START_WIDTH);
  protected readonly viewBox = computed(() => `0 0 ${this.width()} ${HEIGHT}`);
  protected readonly left = LEFT;
  protected readonly right = computed(() => this.width() - RIGHT);
  protected readonly top = TOP;
  protected readonly bottom = HEIGHT - BOTTOM;
  protected readonly height = HEIGHT;
  protected readonly hover = signal<Hover | null>(null);

  constructor() {
    afterNextRender(() => {
      const observer = new ResizeObserver(([entry]) =>
        this.width.set(Math.max(Math.round(entry.contentRect.width), NARROWEST)),
      );
      observer.observe(this.host.nativeElement);
      this.destroyRef.onDestroy(() => observer.disconnect());
    });
  }

  private readonly points = computed(() => this.series().flatMap((line) => line.points));
  private readonly xs = computed(() =>
    [...new Set(this.points().map((point) => point.x))].sort((a, b) => a - b),
  );
  private readonly yRange = computed(() =>
    this.chartScaleService.rangeOf(
      this.points().map((point) => point.y),
      false,
    ),
  );

  protected readonly yTicks = computed<readonly ChartTick[]>(() =>
    this.chartScaleService.valuesOf(this.yRange()).map((value) => ({
      value,
      position: this.yOf(value),
      label: this.yLabel()(value),
    })),
  );

  protected readonly xTicks = computed<readonly ChartTick[]>(() => {
    const xs = this.xs();
    const every = Math.max(1, Math.ceil(xs.length / X_LABELS));
    return xs
      .filter((_, index) => index % every === 0)
      .map((value) => ({ value, position: this.xOf(value), label: this.xLabel()(value) }));
  });

  protected readonly drawn = computed<readonly DrawnSeries[]>(() =>
    this.series().map((line) => {
      const placed = line.points.map((point) => ({ x: this.xOf(point.x), y: this.yOf(point.y) }));
      const path = placed.map((spot, index) => `${index ? 'L' : 'M'}${spot.x},${spot.y}`).join(' ');
      return { name: line.name, colour: line.colour, path, dots: line.dots ? placed : [] };
    }),
  );

  protected point(event: PointerEvent): void {
    const svg = event.currentTarget as SVGSVGElement;
    const box = svg.getBoundingClientRect();
    const x = ((event.clientX - box.left) / box.width) * this.width();
    const nearest = this.xs().reduce(
      (best, value) =>
        Math.abs(this.xOf(value) - x) < Math.abs(this.xOf(best) - x) ? value : best,
      this.xs()[0],
    );
    if (nearest === undefined) {
      return;
    }
    const lines = this.series().flatMap((line) => {
      const found: ChartPoint | undefined = line.points.find((spot) => spot.x === nearest);
      return found ? [{ name: line.name, colour: line.colour, label: found.label }] : [];
    });
    const position = this.xOf(nearest);
    this.hover.set({
      x: position,
      left: Math.min(Math.max((position / this.width()) * 100, TIP_EDGE), 100 - TIP_EDGE),
      lines,
    });
  }

  private xOf(value: number): number {
    const xs = this.xs();
    const first = xs[0] ?? 0;
    const spread = (xs.at(-1) ?? first) - first;
    const share = spread ? (value - first) / spread : 0.5;
    return LEFT + share * (this.width() - LEFT - RIGHT);
  }

  private yOf(value: number): number {
    const { low, high } = this.yRange();
    const share = (value - low) / (high - low);
    return HEIGHT - BOTTOM - share * (HEIGHT - BOTTOM - TOP);
  }
}
