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
import { ChartStack, ChartTick } from './chart-models';
import { ChartScaleService } from './chart-scale.service';

const START_WIDTH = 640;
const NARROWEST = 280;
const HEIGHT = 240;
const LEFT = 52;
const RIGHT = 28;
const TOP = 12;
const BOTTOM = 28;
const GAP = 2;
const CORNER = 3;
const X_LABELS = 6;
const TIP_EDGE = 12;
const BAR_SHARE = 0.6;

interface DrawnPart {
  readonly y: number;
  readonly height: number;
  readonly colour: string;
}

interface DrawnStack {
  readonly label: string;
  readonly lines: readonly string[];
  readonly x: number;
  readonly barWidth: number;
  readonly parts: readonly DrawnPart[];
  readonly middle: number;
  readonly slot: number;
  readonly slotWidth: number;
  readonly showLabel: boolean;
  readonly tipLeft: number;
}

@Component({
  selector: 'app-stacked-bar-chart',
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
        @for (stack of drawn(); track $index; let stackIndex = $index) {
          @for (part of stack.parts; track $index) {
            <rect
              class="bar"
              [class.on]="hovered() === stackIndex"
              [attr.x]="stack.x"
              [attr.y]="part.y"
              [attr.width]="stack.barWidth"
              [attr.height]="part.height"
              [attr.rx]="corner"
              [style.fill]="part.colour"
            />
          }
          @if (stack.showLabel) {
            <text class="axis" text-anchor="middle" [attr.x]="stack.middle" [attr.y]="height - 8">
              {{ stack.label }}
            </text>
          }
          <rect
            class="hit"
            [attr.x]="stack.slot"
            [attr.y]="top"
            [attr.width]="stack.slotWidth"
            [attr.height]="bottom - top"
            (pointerenter)="hovered.set(stackIndex)"
          />
        }
      </svg>
      @if (shown(); as stack) {
        <div class="tip" role="status" [style.left.%]="stack.tipLeft">
          @for (line of stack.lines; track $index) {
            <span class="tip-line">{{ line }}</span>
          }
        </div>
      }
    </div>
  `,
  host: { class: 'chart-host' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StackedBarChart {
  private readonly chartScaleService = inject(ChartScaleService);
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly destroyRef = inject(DestroyRef);

  readonly title = input.required<string>();
  readonly stacks = input.required<readonly ChartStack[]>();
  readonly yLabel = input.required<(value: number) => string>();

  protected readonly width = signal(START_WIDTH);
  protected readonly viewBox = computed(() => `0 0 ${this.width()} ${HEIGHT}`);
  protected readonly left = LEFT;
  protected readonly right = computed(() => this.width() - RIGHT);
  protected readonly top = TOP;
  protected readonly bottom = HEIGHT - BOTTOM;
  protected readonly height = HEIGHT;
  protected readonly corner = CORNER;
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
      this.stacks().map((stack) => stack.parts.reduce((sum, part) => sum + part.value, 0)),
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

  protected readonly drawn = computed<readonly DrawnStack[]>(() => {
    const stacks = this.stacks();
    const slotWidth = (this.width() - LEFT - RIGHT) / Math.max(stacks.length, 1);
    const every = Math.max(1, Math.ceil(stacks.length / X_LABELS));
    return stacks.map((stack, index) => {
      const slot = LEFT + index * slotWidth;
      const barWidth = slotWidth * BAR_SHARE;
      return {
        label: stack.label,
        lines: stack.lines,
        x: slot + (slotWidth - barWidth) / 2,
        barWidth,
        parts: this.partsOf(stack),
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

  private partsOf(stack: ChartStack): readonly DrawnPart[] {
    const drawn: DrawnPart[] = [];
    let below = 0;
    for (const part of stack.parts.filter((one) => one.value > 0)) {
      const bottom = this.yOf(below);
      below += part.value;
      const top = this.yOf(below);
      drawn.push({ y: top, height: Math.max(bottom - top - GAP / 2, 1), colour: part.colour });
    }
    return drawn;
  }

  private yOf(value: number): number {
    const { low, high } = this.range();
    const share = (value - low) / (high - low);
    return HEIGHT - BOTTOM - share * (HEIGHT - BOTTOM - TOP);
  }
}
