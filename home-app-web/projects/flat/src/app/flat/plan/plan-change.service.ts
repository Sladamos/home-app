import { Injectable, inject } from '@angular/core';
import { PlanGeometryService } from './plan-geometry.service';
import {
  FurnitureModel,
  OpeningKind,
  PlanItem,
  PlanLayout,
  PlanOpening,
  PlanRoom,
  Point,
  RoomArea,
  WallLine,
} from './plan-models';

export const SMALLEST_ROOM = 60;
const QUARTER = 90;
const FULL_TURN = 360;
const WALL_REACH = 28;
const CORNER = 10;
const SLIDE_CORNER = 5;
const GRID = 5;
const OPENING_LENGTH: Record<OpeningKind, number> = { DOOR: 85, WINDOW: 140 };

export interface Handle {
  readonly x: number;
  readonly y: number;
}

export interface RoomPull {
  readonly roomId: string;
  readonly handle: Handle;
  readonly point: Point;
}

export interface MeasuredLine {
  readonly from: Point;
  readonly to: Point;
}

interface Stretch {
  readonly start: number;
  readonly length: number;
}

/** Every change gives a new layout; the one passed in stays as it was. */
@Injectable({ providedIn: 'root' })
export class PlanChangeService {
  private readonly planGeometryService = inject(PlanGeometryService);

  newItem({ name, look, color, size }: FurnitureModel, { x, y }: Point): PlanItem {
    return { id: crypto.randomUUID(), name, look, color, size, place: { x, y, rotation: 0 } };
  }

  withItem(layout: PlanLayout, changed: PlanItem): PlanLayout {
    return {
      ...layout,
      items: layout.items.map((item) => (item.id === changed.id ? changed : item)),
    };
  }

  withRoom(layout: PlanLayout, changed: PlanRoom): PlanLayout {
    return {
      ...layout,
      rooms: layout.rooms.map((room) => (room.id === changed.id ? changed : room)),
    };
  }

  withOpening(layout: PlanLayout, changed: PlanOpening): PlanLayout {
    return {
      ...layout,
      openings: layout.openings.map((opening) => (opening.id === changed.id ? changed : opening)),
    };
  }

  without(layout: PlanLayout, partId: string): PlanLayout {
    const stays = ({ id }: { readonly id: string }) => id !== partId;
    return {
      ...layout,
      rooms: layout.rooms.filter(stays),
      openings: layout.openings.filter(stays),
      items: layout.items.filter(stays),
    };
  }

  withItemTurned(layout: PlanLayout, itemId: string): PlanLayout {
    const item = layout.items.find(({ id }) => id === itemId);
    if (!item) {
      return layout;
    }
    const rotation = (item.place.rotation + QUARTER) % FULL_TURN;
    const turned = { ...item, place: { ...item.place, rotation } };
    const place = this.planGeometryService.settled(layout, turned, item.place);
    return this.withItem(layout, { ...turned, place });
  }

  withRoomMoved(layout: PlanLayout, roomId: string, { x, y }: Point): PlanLayout {
    const room = layout.rooms.find(({ id }) => id === roomId);
    if (!room) {
      return layout;
    }
    const across = x - room.area.x;
    const down = y - room.area.y;
    const alone = { rooms: [room] };
    const items = layout.items.map((item) => {
      const { place } = item;
      return this.planGeometryService.roomAt(alone, place)
        ? { ...item, place: { ...place, x: place.x + across, y: place.y + down } }
        : item;
    });
    const openings = layout.openings.map((opening) => {
      const { span } = opening;
      return this.belongsOnlyTo(layout, room, opening)
        ? { ...opening, span: { ...span, x: span.x + across, y: span.y + down } }
        : opening;
    });
    return { ...this.withRoom(layout, { ...room, area: { ...room.area, x, y } }), items, openings };
  }

  withRoomPulled(layout: PlanLayout, { roomId, handle, point }: RoomPull): PlanLayout {
    const room = layout.rooms.find(({ id }) => id === roomId);
    if (!room) {
      return layout;
    }
    const { x, y, width, length } = room.area;
    const across = this.pulled({ start: x, length: width }, handle.x, point.x);
    const down = this.pulled({ start: y, length }, handle.y, point.y);
    const area: RoomArea = {
      x: across.start,
      y: down.start,
      width: across.length,
      length: down.length,
    };
    return this.withRoom(layout, { ...room, area });
  }

  openingAt(layout: PlanLayout, kind: OpeningKind, point: Point): PlanOpening | null {
    const near = this.planGeometryService
      .lines(layout)
      .map((line) => {
        const horizontal = line.direction === 'HORIZONTAL';
        const distance = Math.abs((horizontal ? point.y : point.x) - line.at);
        return { line, distance, along: horizontal ? point.x : point.y };
      })
      .filter(
        ({ line, distance, along }) =>
          distance < WALL_REACH && along > line.from && along < line.to,
      )
      .sort((first, second) => first.distance - second.distance);
    const [nearest] = near;
    const room = nearest ? nearest.line.to - nearest.line.from - 2 * CORNER : 0;
    const length = Math.min(OPENING_LENGTH[kind], room);
    if (length <= 0) {
      return null;
    }
    const from = this.within(nearest.line, {
      start: nearest.along - length / 2,
      length,
      corner: CORNER,
    });
    const span = this.planGeometryService.spanOf({ ...nearest.line, from, to: from + length });
    return { id: crypto.randomUUID(), kind, span };
  }

  withOpeningSlid(layout: PlanLayout, openingId: string, start: number): PlanLayout {
    const opening = layout.openings.find(({ id }) => id === openingId);
    const wall = opening && this.planGeometryService.wallUnder(layout, opening);
    if (!opening || !wall) {
      return layout;
    }
    const { length } = opening.span;
    const from = this.within(wall, { start, length, corner: SLIDE_CORNER });
    const span = this.planGeometryService.spanOf({ ...wall, from, to: from + length });
    return this.withOpening(layout, { ...opening, span });
  }

  withPictureScaled(layout: PlanLayout, line: MeasuredLine, length: number): PlanLayout {
    const { picture } = layout;
    const drawn = Math.hypot(line.to.x - line.from.x, line.to.y - line.from.y);
    if (!picture || drawn === 0) {
      return layout;
    }
    const scale = length / drawn;
    const { x, y, width, length: long } = picture.area;
    const area = { x: x * scale, y: y * scale, width: width * scale, length: long * scale };
    return { ...layout, picture: { ...picture, area } };
  }

  private belongsOnlyTo(layout: PlanLayout, room: PlanRoom, opening: PlanOpening): boolean {
    const others = layout.rooms.filter(({ id }) => id !== room.id);
    const onRoom = this.planGeometryService.wallUnder({ ...layout, rooms: [room] }, opening);
    const onOthers = this.planGeometryService.wallUnder({ ...layout, rooms: others }, opening);
    return onRoom !== undefined && onOthers === undefined;
  }

  private pulled({ start, length }: Stretch, handle: number, value: number): Stretch {
    const end = start + length;
    if (handle === 0) {
      const from = Math.min(value, end - SMALLEST_ROOM);
      return { start: from, length: end - from };
    }
    return handle === 1
      ? { start, length: Math.max(SMALLEST_ROOM, value - start) }
      : { start, length };
  }

  private within(wall: WallLine, wanted: Stretch & { readonly corner: number }): number {
    const { start, length, corner } = wanted;
    const last = wall.to - length - corner;
    const inside = Math.min(last, Math.max(wall.from + corner, start));
    return Math.max(wall.from, Math.round(inside / GRID) * GRID);
  }
}
