import { Injectable } from '@angular/core';
import { getStroke } from 'perfect-freehand';
import { Point, Stroke } from './drawing-models';

const ALMOST_STRAIGHT = 0.06;
const PARTS_OF_CIRCLE = 72;
const EASY_TO_HIT = 8;
const FREEHAND = { thinning: 0.35, smoothing: 0.65, streamline: 0.55, simulatePressure: true };
const STRAIGHT = { thinning: 0, smoothing: 0.65, streamline: 0, simulatePressure: false };

@Injectable({ providedIn: 'root' })
export class DrawingShapeService {
  levelled(start: Point, end: Point): Point {
    const width = Math.abs(end.x - start.x);
    const height = Math.abs(end.y - start.y);
    if (height < width * ALMOST_STRAIGHT) {
      return { x: end.x, y: start.y };
    }
    return width < height * ALMOST_STRAIGHT ? { x: start.x, y: end.y } : end;
  }

  outlineOf(stroke: Stroke): string {
    const options = stroke.shape === 'PEN' ? FREEHAND : STRAIGHT;
    const points = this.traceOf(stroke).map(({ x, y }) => [x, y]);
    const outline = getStroke(points, { ...options, size: stroke.width });
    const corners = outline.map(([x, y]) => ({ x, y }));
    const curves = corners.map((corner, index) => {
      const next = corners[(index + 1) % corners.length];
      return `Q${this.written(corner)} ${this.written(this.middleOf(corner, next))}`;
    });
    const start = this.middleOf(corners[corners.length - 1], corners[0]);
    return `M${this.written(start)}${curves.join('')}Z`;
  }

  touches(stroke: Stroke, spot: Point): boolean {
    const trace = this.traceOf(stroke);
    return trace.some((start, index) => {
      const nearest = this.nearestOn([start, trace[index + 1] ?? start], spot);
      return this.distance(nearest, spot) < stroke.width / 2 + EASY_TO_HIT;
    });
  }

  lowestOf(strokes: readonly Stroke[]): number {
    const lowest = strokes.map((stroke) =>
      this.traceOf(stroke).reduce((low, { y }) => Math.max(low, y + stroke.width), 0),
    );
    return Math.max(0, ...lowest);
  }

  distance(from: Point, to: Point): number {
    return Math.hypot(to.x - from.x, to.y - from.y);
  }

  private traceOf({ shape, points }: Stroke): readonly Point[] {
    if (shape !== 'CIRCLE') {
      return points;
    }
    const [centre, rim = centre] = points;
    const radius = this.distance(centre, rim);
    return Array.from({ length: PARTS_OF_CIRCLE + 1 }, (_, part) => {
      const angle = (part * 2 * Math.PI) / PARTS_OF_CIRCLE;
      return { x: centre.x + radius * Math.cos(angle), y: centre.y + radius * Math.sin(angle) };
    });
  }

  private nearestOn([start, end]: readonly [Point, Point], spot: Point): Point {
    const across = { x: end.x - start.x, y: end.y - start.y };
    const length = across.x ** 2 + across.y ** 2;
    const along = (spot.x - start.x) * across.x + (spot.y - start.y) * across.y;
    const share = length ? Math.max(0, Math.min(1, along / length)) : 0;
    return { x: start.x + share * across.x, y: start.y + share * across.y };
  }

  private middleOf(first: Point, second: Point): Point {
    return { x: (first.x + second.x) / 2, y: (first.y + second.y) / 2 };
  }

  private written({ x, y }: Point): string {
    return `${x.toFixed(1)} ${y.toFixed(1)}`;
  }
}
