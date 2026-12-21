import { Injectable, inject, signal } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { Handle, MeasuredLine, PlanChangeService, SMALLEST_ROOM } from './plan-change.service';
import { PlanEditorService } from './plan-editor.service';
import { PlanGeometryService } from './plan-geometry.service';
import {
  FurnitureModel,
  PlanItem,
  PlanLayout,
  PlanOpening,
  PlanRoom,
  Point,
  RoomArea,
} from './plan-models';
import { PlanToolService } from './plan-tool.service';

const SHORTEST_LINE = 20;

export interface PlanDrag {
  move(point: Point): void;
  drop(): void;
}

/** Shows a change while something is dragged and keeps it as one step when it is dropped. */
@Injectable({ providedIn: 'root' })
export class PlanDragService {
  private readonly planEditorService = inject(PlanEditorService);
  private readonly planChangeService = inject(PlanChangeService);
  private readonly planGeometryService = inject(PlanGeometryService);
  private readonly planToolService = inject(PlanToolService);
  private readonly translocoService = inject(TranslocoService);

  private readonly drawnRoom = signal<RoomArea | null>(null);
  private readonly drawnLine = signal<MeasuredLine | null>(null);

  readonly newRoom = this.drawnRoom.asReadonly();
  readonly line = this.drawnLine.asReadonly();

  newItem(model: FurnitureModel, point: Point): PlanDrag {
    const layout = this.planEditorService.layout();
    const item = this.planChangeService.newItem(model, point);
    this.planToolService.pickItem(item.id);
    return this.itemIn({ ...layout, items: [...layout.items, item] }, item, point);
  }

  item(item: PlanItem, point: Point): PlanDrag {
    return this.itemIn(this.planEditorService.layout(), item, point);
  }

  room(room: PlanRoom, point: Point): PlanDrag {
    const layout = this.planEditorService.layout();
    const { x, y, width, length } = room.area;
    return this.previewing((to) => {
      const place = {
        x: this.nearestEdge(layout, room.id, { axis: 'x', value: x + to.x - point.x, size: width }),
        y: this.nearestEdge(layout, room.id, {
          axis: 'y',
          value: y + to.y - point.y,
          size: length,
        }),
      };
      return this.planChangeService.withRoomMoved(layout, room.id, place);
    });
  }

  handle(room: PlanRoom, handle: Handle): PlanDrag {
    const layout = this.planEditorService.layout();
    return this.previewing((to) => {
      const point = this.onEdges(layout, to, room.id);
      return this.planChangeService.withRoomPulled(layout, { roomId: room.id, handle, point });
    });
  }

  opening({ id, span }: PlanOpening, point: Point): PlanDrag {
    const layout = this.planEditorService.layout();
    const horizontal = span.direction === 'HORIZONTAL';
    return this.previewing((to) => {
      const start = horizontal ? span.x + to.x - point.x : span.y + to.y - point.y;
      return this.planChangeService.withOpeningSlid(layout, id, start);
    });
  }

  drawRoom(point: Point): PlanDrag {
    const layout = this.planEditorService.layout();
    const from = this.onEdges(layout, point, null);
    return {
      move: (moved) => {
        const to = this.onEdges(layout, moved, null);
        this.drawnRoom.set({
          x: Math.min(from.x, to.x),
          y: Math.min(from.y, to.y),
          width: Math.abs(to.x - from.x),
          length: Math.abs(to.y - from.y),
        });
      },
      drop: () => this.keepRoom(layout),
    };
  }

  measure(from: Point): PlanDrag {
    this.planToolService.measured.set(null);
    return {
      move: ({ x, y }) => {
        const level = Math.abs(x - from.x) > Math.abs(y - from.y);
        this.drawnLine.set({ from, to: level ? { x, y: from.y } : { x: from.x, y } });
      },
      drop: () => {
        const line = this.drawnLine();
        this.drawnLine.set(null);
        const length = line ? Math.hypot(line.to.x - from.x, line.to.y - from.y) : 0;
        this.planToolService.measured.set(length < SHORTEST_LINE ? null : line);
      },
    };
  }

  private itemIn(layout: PlanLayout, item: PlanItem, point: Point): PlanDrag {
    const { place } = item;
    return this.previewing((to) => {
      const wanted = { x: place.x + to.x - point.x, y: place.y + to.y - point.y };
      const settled = this.planGeometryService.settled(layout, item, wanted);
      return this.planChangeService.withItem(layout, { ...item, place: settled });
    });
  }

  private previewing(changed: (point: Point) => PlanLayout): PlanDrag {
    return {
      move: (point) => this.planEditorService.preview(changed(point)),
      drop: () => this.planEditorService.commitPreview(),
    };
  }

  private keepRoom(layout: PlanLayout): void {
    const area = this.drawnRoom();
    this.drawnRoom.set(null);
    if (!layout.picture?.shown) {
      this.planToolService.take(null);
    }
    if (area && area.width >= SMALLEST_ROOM && area.length >= SMALLEST_ROOM) {
      const id = crypto.randomUUID();
      const name = this.translocoService.translate('flat.plan.newRoom');
      const room: PlanRoom = { id, name, area, floor: 'WOOD' };
      this.planEditorService.change({ ...layout, rooms: [...layout.rooms, room] });
      this.planToolService.pick(id);
    }
  }

  private onEdges(layout: PlanLayout, { x, y }: Point, skippedRoom: string | null): Point {
    return {
      x: this.planGeometryService.nearEdge(layout, { axis: 'x', value: x, skippedRoom }),
      y: this.planGeometryService.nearEdge(layout, { axis: 'y', value: y, skippedRoom }),
    };
  }

  private nearestEdge(
    layout: PlanLayout,
    skippedRoom: string,
    {
      axis,
      value,
      size,
    }: { readonly axis: 'x' | 'y'; readonly value: number; readonly size: number },
  ): number {
    const start = this.planGeometryService.nearEdge(layout, { axis, value, skippedRoom });
    const end = this.planGeometryService.nearEdge(layout, {
      axis,
      value: value + size,
      skippedRoom,
    });
    return Math.abs(start - value) <= Math.abs(end - size - value) ? start : end - size;
  }
}
