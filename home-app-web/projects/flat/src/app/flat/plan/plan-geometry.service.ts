import { Injectable } from '@angular/core';
import {
  Box,
  FurniturePlace,
  LOOK_OF_RUG,
  PlanItem,
  PlanLayout,
  PlanOpening,
  PlanProblem,
  PlanRoom,
  Point,
  WALL_HALF,
  WallDirection,
  WallLine,
  WallPart,
  WallSpan,
} from './plan-models';

const SQUARE_CENTIMETRES_IN_METRE = 10_000;
const QUARTER = 90;
const DEEPEST_ARM = 90;
const DOOR_SPACE = 60;
const FURNITURE_GRID = 5;
const ROOM_GRID = 10;
const PULL = 14;
const SEARCH_STEP = 20;
const SEARCH_MARGIN = 40;
const TOUCH = 2;
const L_SHAPES = ['lsofa', 'ell'];
const TABLES = ['desk', 'table', 'roundtop'];
const NOWHERE: Box = { left: 0, top: 0, right: 800, bottom: 560 };

export interface EdgeSearch {
  readonly axis: 'x' | 'y';
  readonly value: number;
  readonly skippedRoom: string | null;
}

type Range = readonly [from: number, to: number];

/** Centimetres everywhere; x grows to the right and y grows down. */
@Injectable({ providedIn: 'root' })
export class PlanGeometryService {
  private readonly knownWalls = new WeakMap<PlanLayout, readonly WallPart[]>();

  squareMetres({ rooms }: Pick<PlanLayout, 'rooms'>): number {
    const area = rooms.reduce((sum, room) => sum + room.area.width * room.area.length, 0);
    return area / SQUARE_CENTIMETRES_IN_METRE;
  }

  bounds({ rooms }: Pick<PlanLayout, 'rooms'>): Box {
    if (rooms.length === 0) {
      return NOWHERE;
    }
    const boxes = rooms.map((room) => this.roomBox(room));
    return {
      left: Math.min(...boxes.map(({ left }) => left)),
      top: Math.min(...boxes.map(({ top }) => top)),
      right: Math.max(...boxes.map(({ right }) => right)),
      bottom: Math.max(...boxes.map(({ bottom }) => bottom)),
    };
  }

  roomBox({ area }: PlanRoom): Box {
    const { x, y, width, length } = area;
    return { left: x, top: y, right: x + width, bottom: y + length };
  }

  roomAt({ rooms }: Pick<PlanLayout, 'rooms'>, { x, y }: Point): PlanRoom | undefined {
    return rooms.find((room) => {
      const { left, top, right, bottom } = this.roomBox(room);
      return x >= left && x <= right && y >= top && y <= bottom;
    });
  }

  footprint({ place, size }: Pick<PlanItem, 'place' | 'size'>): Box {
    const sideways = place.rotation % (2 * QUARTER) !== 0;
    const halfWidth = (sideways ? size.depth : size.width) / 2;
    const halfLength = (sideways ? size.width : size.depth) / 2;
    return this.around(place, { x: halfWidth, y: halfLength });
  }

  /** An L-shaped piece counts as two rectangles, so a table fits in its corner. */
  parts(item: PlanItem): readonly Box[] {
    if (!L_SHAPES.includes(item.look)) {
      return [this.footprint(item)];
    }
    const { width, depth } = item.size;
    const right = width / 2;
    const bottom = depth / 2;
    const back: Box = {
      left: -right,
      top: -bottom,
      right,
      bottom: -bottom + Math.min(DEEPEST_ARM, depth / 2),
    };
    const arm: Box = {
      left: right - Math.min(DEEPEST_ARM, width / 2),
      top: -bottom,
      right,
      bottom,
    };
    return [back, arm].map((part) => this.placed(part, item.place));
  }

  around({ x, y }: Point, half: Point): Box {
    return { left: x - half.x, right: x + half.x, top: y - half.y, bottom: y + half.y };
  }

  cross(first: Box, second: Box): boolean {
    return (
      first.left < second.right &&
      first.right > second.left &&
      first.top < second.bottom &&
      first.bottom > second.top
    );
  }

  lines({ rooms }: Pick<PlanLayout, 'rooms'>): readonly WallLine[] {
    const boxes = rooms.map((room) => this.roomBox(room));
    const horizontal = boxes.flatMap(({ left, right, top, bottom }) =>
      [top, bottom].map((at) => ({ at, range: [left, right] as const })),
    );
    const vertical = boxes.flatMap(({ left, right, top, bottom }) =>
      [left, right].map((at) => ({ at, range: [top, bottom] as const })),
    );
    return [...this.merged('HORIZONTAL', horizontal), ...this.merged('VERTICAL', vertical)];
  }

  walls(layout: PlanLayout): readonly WallPart[] {
    const known = this.knownWalls.get(layout);
    if (known) {
      return known;
    }
    const walls = this.lines(layout).flatMap((line) => this.cut(line, layout.openings));
    this.knownWalls.set(layout, walls);
    return walls;
  }

  wallBox({ direction, at, from, to }: WallLine): Box {
    return direction === 'HORIZONTAL'
      ? { left: from, right: to, top: at - WALL_HALF, bottom: at + WALL_HALF }
      : { left: at - WALL_HALF, right: at + WALL_HALF, top: from, bottom: to };
  }

  lineOf({ direction, x, y, length }: WallSpan): WallLine {
    return direction === 'HORIZONTAL'
      ? { direction, at: y, from: x, to: x + length }
      : { direction, at: x, from: y, to: y + length };
  }

  spanOf({ direction, at, from, to }: WallLine): WallSpan {
    const length = to - from;
    return direction === 'HORIZONTAL'
      ? { direction, x: from, y: at, length }
      : { direction, x: at, y: from, length };
  }

  wallUnder(layout: PlanLayout, { span }: PlanOpening): WallLine | undefined {
    const opening = this.lineOf(span);
    return this.lines(layout).find(
      (line) =>
        line.direction === opening.direction &&
        line.at === opening.at &&
        line.from <= opening.from &&
        line.to >= opening.to,
    );
  }

  problems(layout: PlanLayout): readonly PlanProblem[] {
    const solid = layout.items.filter(({ look }) => look !== LOOK_OF_RUG);
    const blocks = this.walls(layout)
      .filter(({ kind }) => kind !== 'DOOR')
      .map((wall) => this.wallBox(wall));
    const doorways = layout.openings
      .filter((opening) => opening.kind === 'DOOR' && this.wallUnder(layout, opening))
      .map((opening) => this.doorway(opening));
    return solid.flatMap((item, position) => {
      const parts = this.parts(item).map((part) => this.shrunk(part));
      const hits = (box: Box) => parts.some((part) => this.cross(part, box));
      const found: PlanProblem[] = [];
      if (!this.roomAt(layout, item.place)) {
        found.push({ kind: 'outside', items: [item] });
      } else if (blocks.some(hits)) {
        found.push({ kind: 'inWall', items: [item] });
      }
      if (doorways.some(hits)) {
        found.push({ kind: 'blocksDoor', items: [item] });
      }
      const covered = solid
        .slice(position + 1)
        .filter((other) => !this.belongTogether(item, other) && this.parts(other).some(hits));
      return [
        ...found,
        ...covered.map((other) => ({ kind: 'overlaps' as const, items: [item, other] })),
      ];
    });
  }

  settled(layout: PlanLayout, item: PlanItem, point: Point): FurniturePlace {
    const { rotation } = item.place;
    const free = {
      x: this.rounded(point.x, FURNITURE_GRID),
      y: this.rounded(point.y, FURNITURE_GRID),
      rotation,
    };
    const room = this.roomAt(layout, point);
    if (!room) {
      return free;
    }
    const inside = this.roomBox(room);
    const { left, right, top, bottom } = this.footprint({ ...item, place: { ...free, ...point } });
    const x = this.against(point.x, [inside.left, inside.right], (right - left) / 2);
    const y = this.against(point.y, [inside.top, inside.bottom], (bottom - top) / 2);
    return { x: x ?? free.x, y: y ?? free.y, rotation };
  }

  freePlace(layout: PlanLayout, item: PlanItem): FurniturePlace {
    const rooms = this.fromLargest(layout);
    for (const room of rooms) {
      for (const point of this.pointsIn(room)) {
        const place = this.settled(layout, item, point);
        if (this.fits(layout, { ...item, place })) {
          return place;
        }
      }
    }
    const { rotation } = item.place;
    return rooms.length > 0
      ? { ...this.middleOf(rooms[0]), rotation }
      : { x: 100, y: 100, rotation };
  }

  fromLargest({ rooms }: PlanLayout): readonly PlanRoom[] {
    const size = ({ area }: PlanRoom) => area.width * area.length;
    return [...rooms].sort((first, second) => size(second) - size(first));
  }

  middleOf({ area }: PlanRoom): Point {
    return {
      x: Math.round(area.x + area.width / 2),
      y: Math.round(area.y + area.length / 2),
    };
  }

  nearEdge({ rooms }: PlanLayout, { axis, value, skippedRoom }: EdgeSearch): number {
    const edges = rooms
      .filter(({ id }) => id !== skippedRoom)
      .map((room) => this.roomBox(room))
      .flatMap(({ left, right, top, bottom }) => (axis === 'x' ? [left, right] : [top, bottom]));
    const near = edges.find((edge) => Math.abs(edge - value) < PULL);
    return near ?? this.rounded(value, ROOM_GRID);
  }

  private fits(layout: PlanLayout, item: PlanItem): boolean {
    if (item.look === LOOK_OF_RUG) {
      return true;
    }
    const problems = this.problems({ ...layout, items: [...layout.items, item] });
    return !problems.some(({ items }) => items.includes(item));
  }

  private *pointsIn(room: PlanRoom): Generator<Point> {
    const { left, right, top, bottom } = this.roomBox(room);
    for (let y = top + SEARCH_MARGIN; y < bottom - SEARCH_STEP; y += SEARCH_STEP) {
      for (let x = left + SEARCH_MARGIN; x < right - SEARCH_STEP; x += SEARCH_STEP) {
        yield { x, y };
      }
    }
  }

  private against(value: number, [start, end]: Range, half: number): number | null {
    const first = start + WALL_HALF + half;
    const last = end - WALL_HALF - half;
    if (Math.abs(value - first) < PULL) {
      return Math.round(first);
    }
    return Math.abs(value - last) < PULL ? Math.floor(last) : null;
  }

  private belongTogether(first: PlanItem, second: PlanItem): boolean {
    const looks = [first.look, second.look];
    return looks.includes('chair') && looks.some((look) => TABLES.includes(look));
  }

  private doorway({ span }: PlanOpening): Box {
    const { direction, at, from, to } = this.lineOf(span);
    return direction === 'HORIZONTAL'
      ? { left: from, right: to, top: at - DOOR_SPACE, bottom: at + DOOR_SPACE }
      : { left: at - DOOR_SPACE, right: at + DOOR_SPACE, top: from, bottom: to };
  }

  private shrunk({ left, right, top, bottom }: Box): Box {
    return {
      left: left + TOUCH,
      right: right - TOUCH,
      top: top + TOUCH,
      bottom: bottom - TOUCH,
    };
  }

  private placed(part: Box, place: FurniturePlace): Box {
    const first = this.turned({ x: part.left, y: part.top }, place.rotation);
    const second = this.turned({ x: part.right, y: part.bottom }, place.rotation);
    return {
      left: place.x + Math.min(first.x, second.x),
      right: place.x + Math.max(first.x, second.x),
      top: place.y + Math.min(first.y, second.y),
      bottom: place.y + Math.max(first.y, second.y),
    };
  }

  private turned({ x, y }: Point, rotation: number): Point {
    const quarters = [
      { x, y },
      { x: -y, y: x },
      { x: -x, y: -y },
      { x: y, y: -x },
    ];
    return quarters[rotation / QUARTER];
  }

  private cut(line: WallLine, openings: readonly PlanOpening[]): readonly WallPart[] {
    const holes = openings
      .map(({ kind, span }) => ({ ...this.lineOf(span), kind }))
      .filter(
        ({ direction, at, from, to }) =>
          direction === line.direction && at === line.at && to > line.from && from < line.to,
      )
      .sort((first, second) => first.from - second.from);
    const parts: WallPart[] = [];
    let from = line.from - WALL_HALF;
    for (const hole of holes) {
      if (hole.from > from) {
        parts.push({ ...line, from, to: hole.from, kind: 'WALL' });
      }
      parts.push(hole);
      from = hole.to;
    }
    if (line.to + WALL_HALF > from) {
      parts.push({ ...line, from, to: line.to + WALL_HALF, kind: 'WALL' });
    }
    return parts;
  }

  private merged(
    direction: WallDirection,
    edges: readonly { readonly at: number; readonly range: Range }[],
  ): readonly WallLine[] {
    const places = [...new Set(edges.map(({ at }) => at))].sort((first, second) => first - second);
    return places.flatMap((at) => {
      const ranges = edges.filter((edge) => edge.at === at).map(({ range }) => range);
      return this.joined(ranges).map(([from, to]) => ({ direction, at, from, to }));
    });
  }

  private joined(ranges: readonly Range[]): readonly Range[] {
    const sorted = [...ranges].sort((first, second) => first[0] - second[0]);
    return sorted.reduce<readonly Range[]>((joined, [from, to]) => {
      const last = joined.at(-1);
      return last && from <= last[1]
        ? [...joined.slice(0, -1), [last[0], Math.max(last[1], to)]]
        : [...joined, [from, to]];
    }, []);
  }

  private rounded(value: number, grid: number): number {
    return Math.round(value / grid) * grid;
  }
}
