import { Injectable, signal } from '@angular/core';
import { DrawingTool, InkColour, PEN_WIDTHS } from './drawing-models';

@Injectable({ providedIn: 'root' })
export class DrawingPenService {
  private readonly chosenTool = signal<DrawingTool>('PEN');
  private readonly chosenColour = signal<InkColour>('INK');
  private readonly chosenWidth = signal<number>(PEN_WIDTHS[0]);

  readonly tool = this.chosenTool.asReadonly();
  readonly colour = this.chosenColour.asReadonly();
  readonly width = this.chosenWidth.asReadonly();

  chooseTool(tool: DrawingTool): void {
    this.chosenTool.set(tool);
  }

  chooseColour(colour: InkColour): void {
    this.chosenColour.set(colour);
    this.putEraserAway();
  }

  chooseWidth(width: number): void {
    this.chosenWidth.set(width);
    this.putEraserAway();
  }

  private putEraserAway(): void {
    this.chosenTool.update((tool) => (tool === 'ERASER' ? 'PEN' : tool));
  }
}
