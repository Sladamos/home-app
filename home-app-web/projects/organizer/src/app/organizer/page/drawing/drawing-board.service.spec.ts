import { TestBed } from '@angular/core/testing';
import { DrawingBoardService } from './drawing-board.service';
import { Point } from './drawing-models';
import { DrawingPenService } from './drawing-pen.service';

describe('DrawingBoardService', () => {
  let drawingBoardService: DrawingBoardService;
  let drawingPenService: DrawingPenService;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [DrawingBoardService] });
    drawingBoardService = TestBed.inject(DrawingBoardService);
    drawingPenService = TestBed.inject(DrawingPenService);
  });

  function draw(...points: readonly Point[]): boolean {
    drawingBoardService.begin(points[0]);
    drawingBoardService.extend(points.slice(1));
    return drawingBoardService.end();
  }

  it('draws with the chosen colour and width and leaves out points next to each other', () => {
    drawingPenService.chooseColour('RED');
    drawingPenService.chooseWidth(12);

    expect(draw({ x: 0, y: 0 }, { x: 1, y: 0 }, { x: 10, y: 0 })).toBe(true);

    expect(drawingBoardService.strokes()).toEqual([
      {
        shape: 'PEN',
        colour: 'RED',
        width: 12,
        points: [
          { x: 0, y: 0 },
          { x: 10, y: 0 },
        ],
      },
    ]);
    expect(drawingBoardService.drawn()).toBeNull();
  });

  it('keeps only both ends of a line and levels it, but not the radius of a circle', () => {
    drawingPenService.chooseTool('LINE');
    draw({ x: 0, y: 0 }, { x: 50, y: 50 }, { x: 200, y: 4 });
    drawingPenService.chooseTool('CIRCLE');
    draw({ x: 0, y: 0 }, { x: 200, y: 4 });

    expect(drawingBoardService.strokes().map(({ points }) => points)).toEqual([
      [
        { x: 0, y: 0 },
        { x: 200, y: 0 },
      ],
      [
        { x: 0, y: 0 },
        { x: 200, y: 4 },
      ],
    ]);
  });

  it('makes a dot with the pen, but no line and no circle without moving', () => {
    expect(draw({ x: 5, y: 5 })).toBe(true);
    drawingPenService.chooseTool('LINE');
    expect(draw({ x: 5, y: 5 })).toBe(false);
    drawingPenService.chooseTool('CIRCLE');
    expect(draw({ x: 5, y: 5 }, { x: 5, y: 5 })).toBe(false);

    expect(drawingBoardService.strokes()).toHaveLength(1);
  });

  it('goes back and forward, and a new stroke ends the way forward', () => {
    draw({ x: 0, y: 0 });
    draw({ x: 100, y: 0 });
    drawingBoardService.undo();
    expect(drawingBoardService.strokes()).toHaveLength(1);
    expect(drawingBoardService.canRedo()).toBe(true);
    drawingBoardService.redo();
    expect(drawingBoardService.strokes()).toHaveLength(2);

    drawingBoardService.undo();
    draw({ x: 200, y: 0 });
    expect(drawingBoardService.canRedo()).toBe(false);
    drawingBoardService.undo();
    drawingBoardService.undo();
    expect(drawingBoardService.strokes()).toEqual([]);
    expect(drawingBoardService.canUndo()).toBe(false);
    expect(drawingBoardService.undo()).toBe(false);
  });

  it('erases whole strokes and brings back everything erased with one move', () => {
    draw({ x: 0, y: 0 }, { x: 0, y: 100 });
    draw({ x: 50, y: 0 }, { x: 50, y: 100 });
    draw({ x: 300, y: 0 });
    drawingPenService.chooseTool('ERASER');

    expect(draw({ x: 0, y: 50 }, { x: 50, y: 50 })).toBe(true);
    expect(drawingBoardService.strokes()).toHaveLength(1);
    expect(draw({ x: 700, y: 50 })).toBe(false);

    drawingBoardService.undo();
    expect(drawingBoardService.strokes()).toHaveLength(3);
  });

  it('forgets its history when another drawing is shown', () => {
    draw({ x: 0, y: 0 });
    drawingBoardService.show([]);

    expect(drawingBoardService.canUndo()).toBe(false);
    expect(drawingBoardService.strokes()).toEqual([]);
  });

  it('draws again after a colour or a width is chosen with the eraser in hand', () => {
    drawingPenService.chooseTool('ERASER');
    drawingPenService.chooseColour('BLUE');
    expect(drawingPenService.tool()).toBe('PEN');

    drawingPenService.chooseTool('LINE');
    drawingPenService.chooseWidth(6);
    expect(drawingPenService.tool()).toBe('LINE');
  });
});
