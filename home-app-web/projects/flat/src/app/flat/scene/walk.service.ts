import { Injectable, inject } from '@angular/core';
import { PlanGeometryService } from '../plan/plan-geometry.service';
import { LOOK_OF_RUG, PlanLayout, Point, WallPart } from '../plan/plan-models';

const BODY_HALF = 14;
const COMFORTABLE_HALF = 18;
const TALL = 130;
const LOOK_OF_LAMP = 'lamp';
const STEP = 20;
const MARGIN = 40;

export interface WalkStart {
  readonly point: Point;
  readonly look: number;
}

/** Only walls and tall furniture stop the walk, so nobody gets stuck between a sofa and a table. */
@Injectable({ providedIn: 'root' })
export class WalkService {
  private readonly planGeometryService = inject(PlanGeometryService);

  isFree(layout: PlanLayout, point: Point): boolean {
    if (!this.planGeometryService.roomAt(layout, point)) {
      return false;
    }
    const body = this.planGeometryService.around(point, { x: BODY_HALF, y: BODY_HALF });
    const inWall = this.planGeometryService
      .walls(layout)
      .filter((wall) => !this.leadsToRoom(layout, wall))
      .some((wall) => this.planGeometryService.cross(body, this.planGeometryService.wallBox(wall)));
    const inFurniture = layout.items
      .filter(({ size, look }) => size.height > TALL && look !== LOOK_OF_LAMP)
      .some((item) =>
        this.planGeometryService.cross(body, this.planGeometryService.footprint(item)),
      );
    return !inWall && !inFurniture;
  }

  moved(layout: PlanLayout, point: Point, step: Point): Point {
    const sideways = { x: point.x + step.x, y: point.y };
    const reached = this.isFree(layout, sideways) ? sideways : point;
    const onwards = { x: reached.x, y: reached.y + step.y };
    return this.isFree(layout, onwards) ? onwards : reached;
  }

  start(layout: PlanLayout): WalkStart {
    const [largest] = this.planGeometryService.fromLargest(layout);
    const middle = this.planGeometryService.middleOf(largest);
    const open = this.largestOpenSpace(layout);
    const { left, right, top, bottom } = this.planGeometryService.roomBox(largest);
    const inside = open.filter(({ x, y }) => x > left && x < right && y > top && y < bottom);
    const distance = ({ x, y }: Point) => Math.hypot(x - middle.x, y - middle.y);
    const places = [...(inside.length > 0 ? inside : open)];
    places.sort((first, second) => distance(second) - distance(first));
    const point = places[0] ?? middle;
    return { point, look: Math.atan2(middle.x - point.x, point.y - middle.y) };
  }

  leadsToRoom(layout: PlanLayout, { kind, direction, at, from, to }: WallPart): boolean {
    if (kind !== 'DOOR') {
      return false;
    }
    const middle = (from + to) / 2;
    return [at - STEP, at + STEP].every((side) => {
      const point = direction === 'HORIZONTAL' ? { x: middle, y: side } : { x: side, y: middle };
      return this.planGeometryService.roomAt(layout, point) !== undefined;
    });
  }

  private largestOpenSpace(layout: PlanLayout): readonly Point[] {
    const seen = new Set<string>();
    let largest: readonly Point[] = [];
    for (const start of this.places(layout)) {
      const space = this.spaceAround(layout, start, seen);
      if (space.length > largest.length) {
        largest = space;
      }
    }
    return largest;
  }

  private spaceAround(layout: PlanLayout, start: Point, seen: Set<string>): readonly Point[] {
    const space: Point[] = [];
    const waiting = [start];
    for (let point = waiting.pop(); point; point = waiting.pop()) {
      const key = `${point.x},${point.y}`;
      if (seen.has(key) || !this.isComfortable(layout, point)) {
        continue;
      }
      const { x, y } = point;
      seen.add(key);
      space.push(point);
      waiting.push({ x: x + STEP, y }, { x: x - STEP, y }, { x, y: y + STEP }, { x, y: y - STEP });
    }
    return space;
  }

  private places({ rooms }: PlanLayout): readonly Point[] {
    const onGrid = (value: number) => Math.round(value / STEP) * STEP;
    return rooms.flatMap(({ area }) => {
      const across = Math.max(0, Math.floor((area.width - 2 * MARGIN) / STEP) + 1);
      const down = Math.max(0, Math.floor((area.length - 2 * MARGIN) / STEP) + 1);
      return Array.from({ length: across * down }, (_, position) => ({
        x: onGrid(area.x + MARGIN) + (position % across) * STEP,
        y: onGrid(area.y + MARGIN) + Math.floor(position / across) * STEP,
      }));
    });
  }

  private isComfortable(layout: PlanLayout, point: Point): boolean {
    const half = { x: COMFORTABLE_HALF, y: COMFORTABLE_HALF };
    const body = this.planGeometryService.around(point, half);
    const onFurniture = layout.items
      .filter(({ look }) => look !== LOOK_OF_RUG)
      .flatMap((item) => this.planGeometryService.parts(item))
      .some((part) => this.planGeometryService.cross(body, part));
    return !onFurniture && this.isFree(layout, point);
  }
}
