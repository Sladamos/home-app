import { TestBed } from '@angular/core/testing';
import { Stroke } from './drawing-models';
import { DrawingShapeService } from './drawing-shape.service';

function stroke(shape: Stroke['shape'], points: readonly (readonly [number, number])[]): Stroke {
  return { shape, colour: 'INK', width: 6, points: points.map(([x, y]) => ({ x, y })) };
}

describe('DrawingShapeService', () => {
  let drawingShapeService: DrawingShapeService;

  beforeEach(() => {
    drawingShapeService = TestBed.inject(DrawingShapeService);
  });

  it.each([
    [
      { x: 200, y: 105 },
      { x: 200, y: 100 },
    ],
    [
      { x: 97, y: 300 },
      { x: 100, y: 300 },
    ],
    [
      { x: 200, y: 120 },
      { x: 200, y: 120 },
    ],
    [
      { x: 100, y: 100 },
      { x: 100, y: 100 },
    ],
  ])('straightens a line that is almost level or upright: %o', (end, expected) => {
    expect(drawingShapeService.levelled({ x: 100, y: 100 }, end)).toEqual(expected);
  });

  it('finds a line also between its ends', () => {
    const line = stroke('LINE', [
      [0, 0],
      [400, 0],
    ]);

    expect(drawingShapeService.touches(line, { x: 200, y: 5 })).toBe(true);
    expect(drawingShapeService.touches(line, { x: 200, y: 40 })).toBe(false);
    expect(drawingShapeService.touches(line, { x: 460, y: 0 })).toBe(false);
  });

  it('finds a circle on its rim, not inside it', () => {
    const circle = stroke('CIRCLE', [
      [100, 100],
      [150, 100],
    ]);

    expect(drawingShapeService.touches(circle, { x: 100, y: 150 })).toBe(true);
    expect(drawingShapeService.touches(circle, { x: 100, y: 100 })).toBe(false);
  });

  it('draws an outline of every shape, a single dot too', () => {
    const dot = stroke('PEN', [[10, 10]]);
    const circle = stroke('CIRCLE', [
      [100, 100],
      [150, 100],
    ]);

    expect(drawingShapeService.outlineOf(dot)).toMatch(/^M.*Z$/);
    expect(drawingShapeService.outlineOf(circle)).toMatch(/^M.*Z$/);
    expect(drawingShapeService.outlineOf(dot)).not.toContain('NaN');
  });

  it('draws a line and a circle exactly, without thicker ends', () => {
    const line = stroke('LINE', [
      [0, 10],
      [100, 10],
    ]);
    const circle = stroke('CIRCLE', [
      [100, 100],
      [150, 100],
    ]);

    expect(drawingShapeService.outlineOf(line)).toBe(
      'M0.0 13.0L100.0 13.0A3 3 0 0 0 100.0 7.0L0.0 7.0A3 3 0 0 0 0.0 13.0Z',
    );
    expect(drawingShapeService.outlineOf(circle)).toBe(
      'M153.0 100.0A53 53 0 0 1 47.0 100.0A53 53 0 0 1 153.0 100.0Z' +
        'M147.0 100.0A47 47 0 0 0 53.0 100.0A47 47 0 0 0 147.0 100.0Z',
    );
  });

  it('knows how low a drawing reaches', () => {
    const circle = stroke('CIRCLE', [
      [100, 100],
      [150, 100],
    ]);
    const line = stroke('LINE', [
      [0, 20],
      [10, 120],
    ]);

    expect(drawingShapeService.lowestOf([line, circle])).toBeCloseTo(156);
    expect(drawingShapeService.lowestOf([])).toBe(0);
  });
});
