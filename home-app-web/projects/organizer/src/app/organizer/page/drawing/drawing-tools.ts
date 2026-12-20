import { ChangeDetectionStrategy, Component, inject, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { NoteIcon, NoteIconName } from '../note-icon';
import { DrawingBoardService } from './drawing-board.service';
import { DRAWING_TOOLS, DrawingTool, INK_COLOURS, PEN_WIDTHS } from './drawing-models';
import { DrawingPenService } from './drawing-pen.service';

const ICONS: Readonly<Record<DrawingTool, NoteIconName>> = {
  PEN: 'pen',
  LINE: 'ruler',
  CIRCLE: 'compass',
  ERASER: 'eraser',
};

@Component({
  selector: 'app-drawing-tools',
  imports: [NoteIcon, TranslocoDirective],
  template: `
    <div
      class="draw-tools"
      role="toolbar"
      data-testid="draw-tools"
      *transloco="let t"
      [attr.aria-label]="t('organizer.page.drawing.tools')"
    >
      <span>
        @for (tool of tools; track tool) {
          <button
            type="button"
            [attr.data-testid]="'draw-' + tool"
            [attr.aria-pressed]="tool === drawingPenService.tool()"
            [attr.aria-label]="t('organizer.page.drawing.tool.' + tool)"
            [attr.title]="t('organizer.page.drawing.tool.' + tool)"
            (click)="drawingPenService.chooseTool(tool); used.emit()"
          >
            <app-note-icon [name]="icons[tool]" />
          </button>
        }
      </span>
      <span [class.unused]="drawingPenService.tool() === 'ERASER'">
        @for (colour of colours; track colour) {
          <button
            type="button"
            class="ink"
            [attr.data-testid]="'draw-' + colour"
            [attr.aria-pressed]="colour === drawingPenService.colour()"
            [attr.aria-label]="t('organizer.page.drawing.colour.' + colour)"
            [attr.title]="t('organizer.page.drawing.colour.' + colour)"
            (click)="drawingPenService.chooseColour(colour); used.emit()"
          >
            <i [attr.data-ink]="colour"></i>
          </button>
        }
      </span>
      <span [class.unused]="drawingPenService.tool() === 'ERASER'">
        @for (width of widths; track width) {
          <button
            type="button"
            [attr.data-testid]="'draw-width-' + width"
            [attr.aria-pressed]="width === drawingPenService.width()"
            [attr.aria-label]="t('organizer.page.drawing.width.' + width)"
            [attr.title]="t('organizer.page.drawing.width.' + width)"
            (click)="drawingPenService.chooseWidth(width); used.emit()"
          >
            <i class="weight" [style.height.px]="width"></i>
          </button>
        }
      </span>
      <span>
        <button
          type="button"
          data-testid="draw-undo"
          [disabled]="!drawingBoardService.canUndo()"
          [attr.aria-label]="t('organizer.page.drawing.undo')"
          [attr.title]="t('organizer.page.drawing.undo')"
          (click)="undone.emit()"
        >
          <app-note-icon name="undo" />
        </button>
        <button
          type="button"
          data-testid="draw-redo"
          [disabled]="!drawingBoardService.canRedo()"
          [attr.aria-label]="t('organizer.page.drawing.redo')"
          [attr.title]="t('organizer.page.drawing.redo')"
          (click)="redone.emit()"
        >
          <app-note-icon name="redo" />
        </button>
      </span>
      <button type="button" class="draw-done" data-testid="draw-done" (click)="finished.emit()">
        {{ t('organizer.page.drawing.done') }}
      </button>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DrawingTools {
  protected readonly drawingPenService = inject(DrawingPenService);
  protected readonly drawingBoardService = inject(DrawingBoardService);

  readonly used = output();
  readonly undone = output();
  readonly redone = output();
  readonly finished = output();

  protected readonly tools = DRAWING_TOOLS;
  protected readonly icons = ICONS;
  protected readonly colours = INK_COLOURS;
  protected readonly widths = PEN_WIDTHS;
}
