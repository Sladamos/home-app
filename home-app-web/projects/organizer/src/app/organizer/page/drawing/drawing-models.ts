export const STROKE_SHAPES = ['PEN', 'LINE', 'CIRCLE'] as const;
export type StrokeShape = (typeof STROKE_SHAPES)[number];

export const DRAWING_TOOLS = [...STROKE_SHAPES, 'ERASER'] as const;
export type DrawingTool = (typeof DRAWING_TOOLS)[number];

export const INK_COLOURS = ['INK', 'RED', 'ORANGE', 'GREEN', 'BLUE', 'VIOLET'] as const;
export type InkColour = (typeof INK_COLOURS)[number];

export const PEN_WIDTHS = [3, 6, 12] as const;

export const DRAWING_WIDTH = 800;
export const USUAL_DRAWING_HEIGHT = 360;

export interface Point {
  readonly x: number;
  readonly y: number;
}

export interface Stroke {
  readonly shape: StrokeShape;
  readonly colour: InkColour;
  readonly width: number;
  readonly points: readonly Point[];
}
