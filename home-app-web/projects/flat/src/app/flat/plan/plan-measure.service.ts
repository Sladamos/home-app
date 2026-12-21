import { Injectable, inject } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { PlanGeometryService } from './plan-geometry.service';
import { PlanItem, PlanLayout, PlanRoom, WALL_HALF } from './plan-models';

const OUTSIDE = 42;
const INSIDE = 34;
const TICK = 6;
const SMALLEST_GAP = 3;
const METRE = 100;

export interface Dimension {
  readonly d: string;
  readonly x: number;
  readonly y: number;
  readonly turn: string | null;
  readonly text: string;
}

type Line = readonly [x1: number, y1: number, x2: number, y2: number];

@Injectable({ providedIn: 'root' })
export class PlanMeasureService {
  private readonly planGeometryService = inject(PlanGeometryService);
  private readonly localFormatService = inject(LocalFormatService);

  whole(layout: PlanLayout): readonly Dimension[] {
    if (layout.rooms.length === 0) {
      return [];
    }
    const { left, top, right, bottom } = this.planGeometryService.bounds(layout);
    const metres = (length: number) => `${this.localFormatService.number(length / METRE, 2)} m`;
    return [
      this.dimension([left, top - OUTSIDE, right, top - OUTSIDE], metres(right - left)),
      this.dimension([left - OUTSIDE, top, left - OUTSIDE, bottom], metres(bottom - top)),
    ];
  }

  room({ area }: PlanRoom): readonly Dimension[] {
    const { x, y, width, length } = area;
    return [
      this.dimension([x, y + INSIDE, x + width, y + INSIDE], String(width)),
      this.dimension([x + INSIDE, y, x + INSIDE, y + length], String(length)),
    ];
  }

  /** How far furniture stands from the walls of its room. */
  item(layout: PlanLayout, item: PlanItem): readonly Dimension[] {
    const room = this.planGeometryService.roomAt(layout, item.place);
    if (!room) {
      return [];
    }
    const { x, y } = item.place;
    const walls = this.planGeometryService.roomBox(room);
    const own = this.planGeometryService.footprint(item);
    const gaps: readonly Line[] = [
      [walls.left + WALL_HALF, y, own.left, y],
      [own.right, y, walls.right - WALL_HALF, y],
      [x, walls.top + WALL_HALF, x, own.top],
      [x, own.bottom, x, walls.bottom - WALL_HALF],
    ];
    return gaps
      .map((gap) => ({ gap, length: Math.round(gap[2] - gap[0] + gap[3] - gap[1]) }))
      .filter(({ length }) => length > SMALLEST_GAP)
      .map(({ gap, length }) => this.dimension(gap, String(length)));
  }

  private dimension([x1, y1, x2, y2]: Line, text: string): Dimension {
    const level = y1 === y2;
    const [x, y] = [(x1 + x2) / 2, (y1 + y2) / 2];
    const ends = level
      ? `M${x1} ${y1 - TICK}v${2 * TICK}M${x2} ${y2 - TICK}v${2 * TICK}`
      : `M${x1 - TICK} ${y1}h${2 * TICK}M${x2 - TICK} ${y2}h${2 * TICK}`;
    return {
      d: `M${x1} ${y1}L${x2} ${y2}${ends}`,
      x,
      y,
      turn: level ? null : `rotate(-90 ${x} ${y})`,
      text,
    };
  }
}
