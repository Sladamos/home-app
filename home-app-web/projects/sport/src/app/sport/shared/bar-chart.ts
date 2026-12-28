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
import { ChartBar, ChartTick } from './chart-models';
import { ChartScaleService } from './chart-scale.service';

const START_WIDTH = 640;
const NARROWEST = 280;
const HEIGHT = 240;
const LEFT = 52;
const RIGHT = 28;
const TOP = 12;
const BOTTOM = 28;
const GAP = 2;
const CORNER = 4;
const X_LABELS = 6;
const TIP_EDGE = 12;

interface DrawnBar {
  readonly label: string;
  readonly title: string;
  readonly path: string;
  readonly middle: number;
  readonly slot: number;
  readonly slotWidth: number;
  readonly showLabel: boolean;
  readonly tipLeft: number;
}

@Component({
  selector: 'app-bar-chart',
  template: `
    <div class="chart">
      <svg
        [attr.viewBox]="viewBox()"
        role="img"
        [attr.aria-label]="title()"
        (pointerleave)="hovered.set(null)"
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
        @for (bar of drawn(); track $index) {
          <path
            class="bar"
            [class.on]="hovered() === $index"
            [attr.d]="bar.path"
            [style.fill]="colour()"
          />
          @if (bar.showLabel) {
            <text class="axis" text-anchor="middle" [attr.x]="bar.middle" [attr.y]="height - 8">
              {{ bar.label }}
            </text>
          }
          <rect
            class="hit"
            [attr.x]="bar.slot"
            [attr.y]="top"
            [attr.width]="bar.slotWidth"
            [attr.height]="bottom - top"
            (pointerenter)="hovered.set($index)"
          />
        }
      </svg>
      @if (shown(); as bar) {
        <div class="tip" role="status" [style.left.%]="bar.tipLeft">
          <span [style.--c]="colour()">{{ bar.title }}</span>
        </div>
      }
    </div>
  `,
  host: { class: 'chart-host' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BarChart {
  private readonly chartScaleService = inject(ChartScaleService);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly destroyRef = inject(DestroyRef);

  readonly title = input.required<string>();
  readonly bars = input.required<readonly ChartBar[]>();
  readonly colour = input.required<string>();
  readonly yLabel = input.required<(value: number) => string>();

  protected readonly width = signal(START_WIDTH);
  protected readonly viewBox = computed(() => `0 0 ${this.width()} ${HEIGHT}`);
  protected readonly left = LEFT;
  protected readonly right = computed(() => this.width() - RIGHT);
  protected readonly top = TOP;
  protected readonly bottom = HEIGHT - BOTTOM;
  protected readonly height = HEIGHT;
  protected readonly hovered = signal<number | null>(null);

  constructor() {
    afterNextRender(() => {
      const observer = new ResizeObserver(([entry]) =>
        this.width.set(Math.max(Math.round(entry.contentRect.width), NARROWEST)),
      );
      observer.observe(this.host.nativeElement);
      this.destroyRef.onDestroy(() => observer.disconnect());
    });
  }

  private readonly range = computed(() =>
    this.chartScaleService.rangeOf(
      this.bars().map((bar) => bar.value),
      true,
    ),
  );

  protected readonly yTicks = computed<readonly ChartTick[]>(() =>
    this.chartScaleService.valuesOf(this.range()).map((value) => ({
      value,
      position: this.yOf(value),
      label: this.yLabel()(value),
    })),
  );

  protected readonly drawn = computed<readonly DrawnBar[]>(() => {
    const bars = this.bars();
    const slotWidth = (this.width() - LEFT - RIGHT) / Math.max(bars.length, 1);
    const every = Math.max(1, Math.ceil(bars.length / X_LABELS));
    return bars.map((bar, index) => {
      const slot = LEFT + index * slotWidth;
      const barWidth = slotWidth * 0.6;
      const x = slot + (slotWidth - barWidth) / 2;
      return {
        label: bar.label,
        title: bar.title,
        path: this.barPath(x, barWidth, bar.value),
        middle: slot + slotWidth / 2,
        slot,
        slotWidth: slotWidth - GAP,
        showLabel: index % every === 0,
        tipLeft: Math.min(
          Math.max(((slot + slotWidth / 2) / this.width()) * 100, TIP_EDGE),
          100 - TIP_EDGE,
        ),
      };
    });
  });

  protected readonly shown = computed(() => {
    const index = this.hovered();
    return index === null ? null : (this.drawn()[index] ?? null);
  });

  private barPath(x: number, barWidth: number, value: number): string {
    const base = this.yOf(0);
    const top = this.yOf(value);
    if (base - top < 1) {
      return '';
    }
    const corner = Math.min(CORNER, (base - top) / 2, barWidth / 2);
    const right = x + barWidth;
    return [
      `M${x},${base}`,
      `V${top + corner}`,
      `Q${x},${top} ${x + corner},${top}`,
      `H${right - corner}`,
      `Q${right},${top} ${right},${top + corner}`,
      `V${base}`,
      'Z',
    ].join(' ');
  }

  private yOf(value: number): number {
    const { low, high } = this.range();
    const share = (value - low) / (high - low);
    return HEIGHT - BOTTOM - share * (HEIGHT - BOTTOM - TOP);
  }
}
