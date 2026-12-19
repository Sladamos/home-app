import { Injectable, computed, inject, signal } from '@angular/core';
import { Point, Stroke } from './drawing-models';
import { DrawingPenService } from './drawing-pen.service';
import { DrawingShapeService } from './drawing-shape.service';

const SHORTEST_MOVE = 1.5;

type Strokes = readonly Stroke[];

@Injectable()
export class DrawingBoardService {
  private readonly drawingPenService = inject(DrawingPenService);
  private readonly drawingShapeService = inject(DrawingShapeService);

  private readonly current = signal<Strokes>([]);
  private readonly past = signal<readonly Strokes[]>([]);
  private readonly future = signal<readonly Strokes[]>([]);
  private readonly currentlyDrawn = signal<Stroke | null>(null);
  private beforeErasing: Strokes | null = null;

  readonly strokes = this.current.asReadonly();
  readonly drawn = this.currentlyDrawn.asReadonly();
  readonly canUndo = computed(() => this.past().length > 0);
  readonly canRedo = computed(() => this.future().length > 0);

  show(strokes: Strokes): void {
    this.current.set(strokes);
    this.past.set([]);
    this.future.set([]);
    this.currentlyDrawn.set(null);
    this.beforeErasing = null;
  }

  begin(spot: Point): void {
    const shape = this.drawingPenService.tool();
    if (shape === 'ERASER') {
      this.beforeErasing = this.current();
      this.erase(spot);
      return;
    }
    const colour = this.drawingPenService.colour();
    const width = this.drawingPenService.width();
    this.currentlyDrawn.set({ shape, colour, width, points: [spot] });
  }

  extend(spots: readonly Point[]): void {
    if (this.beforeErasing) {
      spots.forEach((spot) => this.erase(spot));
      return;
    }
    this.currentlyDrawn.update((drawn) =>
      spots.reduce((stroke, spot) => stroke && this.extended(stroke, spot), drawn),
    );
  }

  end(): boolean {
    const before = this.beforeErasing;
    const drawn = this.currentlyDrawn();
    this.beforeErasing = null;
    this.currentlyDrawn.set(null);
    if (before && before.length !== this.current().length) {
      this.remember(before);
      return true;
    }
    if (drawn && this.isWorthKeeping(drawn)) {
      this.remember(this.current());
      this.current.update((strokes) => [...strokes, drawn]);
      return true;
    }
    return false;
  }

  undo(): boolean {
    const strokes = this.past().at(-1);
    if (!strokes) {
      return false;
    }
    this.future.update((future) => [...future, this.current()]);
    this.past.update((past) => past.slice(0, -1));
    this.current.set(strokes);
    return true;
  }

  redo(): boolean {
    const strokes = this.future().at(-1);
    if (!strokes) {
      return false;
    }
    this.past.update((past) => [...past, this.current()]);
    this.future.update((future) => future.slice(0, -1));
    this.current.set(strokes);
    return true;
  }

  private remember(strokes: Strokes): void {
    this.past.update((past) => [...past, strokes]);
    this.future.set([]);
  }

  private erase(spot: Point): void {
    this.current.update((strokes) =>
      strokes.filter((stroke) => !this.drawingShapeService.touches(stroke, spot)),
    );
  }

  private extended(stroke: Stroke, spot: Point): Stroke {
    const { shape, points } = stroke;
    const [start] = points;
    if (shape === 'LINE') {
      return { ...stroke, points: [start, this.drawingShapeService.levelled(start, spot)] };
    }
    if (shape === 'CIRCLE') {
      return { ...stroke, points: [start, spot] };
    }
    const moved = this.drawingShapeService.distance(points[points.length - 1], spot);
    return moved > SHORTEST_MOVE ? { ...stroke, points: [...points, spot] } : stroke;
  }

  private isWorthKeeping({ shape, points }: Stroke): boolean {
    const [start, end = start] = points;
    return shape === 'PEN' || this.drawingShapeService.distance(start, end) > SHORTEST_MOVE;
  }
}
