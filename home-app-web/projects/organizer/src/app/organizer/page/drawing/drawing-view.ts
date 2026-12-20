import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Injector,
  afterNextRender,
  computed,
  inject,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { DrawingBoardService } from './drawing-board.service';
import { DRAWING_WIDTH, Point, USUAL_DRAWING_HEIGHT } from './drawing-models';
import { DrawingPenService } from './drawing-pen.service';
import { DrawingShapeService } from './drawing-shape.service';
import { DrawingTools } from './drawing-tools';
import { NoteDrawingService } from './note-drawing.service';

const LOWEST_HEIGHT = 160;
const GREATEST_HEIGHT = 1600;
const HEIGHT_STEP = 40;

export interface ShownDrawing {
  readonly id: string;
  readonly height: number;
}

export interface FinishedDrawing {
  readonly empty: boolean;
  readonly byKey: boolean;
}

@Component({
  selector: 'app-drawing-view',
  imports: [DrawingTools, TranslocoDirective],
  providers: [DrawingBoardService],
  template: `
    <ng-container *transloco="let t">
      @if (editing()) {
        <app-drawing-tools
          (used)="focusArea()"
          (undone)="undo()"
          (redone)="redo()"
          (finished)="finish(true)"
        />
      }
      @if (failed()) {
        <div class="empty" role="alert" data-testid="drawing-failed">
          <strong>{{ t('organizer.page.drawing.failed') }}</strong>
          <button type="button" class="btn" data-testid="drawing-retry" (click)="read()">
            {{ t('organizer.retry') }}
          </button>
        </div>
      } @else {
        <div
          #area
          class="draw-area"
          tabindex="0"
          data-testid="draw-area"
          [attr.role]="editing() ? 'img' : 'button'"
          [attr.aria-label]="
            t(editing() ? 'organizer.page.block.drawing' : 'organizer.page.drawing.edit')
          "
          [attr.data-tool]="drawingPenService.tool()"
          (pointerdown)="press($event)"
          (pointermove)="move($event)"
          (pointerup)="release()"
          (pointercancel)="release()"
          (keydown.enter)="startByKey($event)"
        >
          <svg #paper aria-hidden="true" [attr.viewBox]="'0 0 ' + width + ' ' + shown().height">
            @for (outline of outlines(); track $index) {
              <path class="stroke" [attr.data-ink]="outline.colour" [attr.d]="outline.path" />
            }
            @if (drawn(); as outline) {
              <path [attr.data-ink]="outline.colour" [attr.d]="outline.path" />
            }
            @if (centre(); as centre) {
              <circle r="4" data-ink="INK" [attr.cx]="centre.x" [attr.cy]="centre.y" />
            }
          </svg>
        </div>
      }
      @if (editing()) {
        <button
          type="button"
          class="draw-size"
          data-testid="draw-size"
          [attr.aria-label]="t('organizer.page.drawing.height')"
          [attr.title]="t('organizer.page.drawing.height')"
          (pointerdown)="grab($event)"
          (pointermove)="stretch($event)"
          (pointerup)="letGo()"
          (pointercancel)="letGo()"
          (keydown.arrowup)="step($event, -1)"
          (keydown.arrowdown)="step($event, 1)"
        ></button>
      }
    </ng-container>
  `,
  host: {
    class: 'drawing',
    contenteditable: 'false',
    'data-testid': 'note-drawing',
    '[class.edited]': 'editing()',
    '(document:pointerdown)': 'finishOutside($event)',
    '(keydown)': 'useKey($event)',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class DrawingView {
  private readonly host = inject<ElementRef<HTMLElement>>(ElementRef);
  private readonly injector = inject(Injector);
  private readonly noteDrawingService = inject(NoteDrawingService);
  private readonly drawingShapeService = inject(DrawingShapeService);
  private readonly drawingBoardService = inject(DrawingBoardService);
  protected readonly drawingPenService = inject(DrawingPenService);

  readonly changed = output<ShownDrawing>();
  readonly finished = output<FinishedDrawing>();

  protected readonly width = DRAWING_WIDTH;
  protected readonly shown = signal<ShownDrawing>({ id: '', height: USUAL_DRAWING_HEIGHT });
  protected readonly failed = signal(false);
  private readonly ready = signal(false);
  private readonly currentlyEditing = signal(false);
  protected readonly editing = this.currentlyEditing.asReadonly();

  protected readonly outlines = computed(() =>
    this.drawingBoardService.strokes().map((stroke) => ({
      colour: stroke.colour,
      path: this.drawingShapeService.outlineOf(stroke),
    })),
  );
  protected readonly drawn = computed(() => {
    const stroke = this.drawingBoardService.drawn();
    return stroke && { colour: stroke.colour, path: this.drawingShapeService.outlineOf(stroke) };
  });
  protected readonly centre = computed(() => {
    const stroke = this.drawingBoardService.drawn();
    return stroke?.shape === 'CIRCLE' ? stroke.points[0] : null;
  });

  private readonly area = viewChild<ElementRef<HTMLElement>>('area');
  private readonly paper = viewChild<ElementRef<SVGElement>>('paper');
  private pressed = false;
  private grabbed: { readonly at: number; readonly height: number } | null = null;

  show(drawing: ShownDrawing): Promise<void> {
    const before = this.shown();
    this.shown.set(drawing);
    return drawing.id === before.id && this.ready() ? Promise.resolve() : this.read();
  }

  start(): void {
    if (this.editing() || !this.ready()) {
      return;
    }
    if (!this.drawingBoardService.strokes().length) {
      this.drawingPenService.chooseTool('PEN');
    }
    this.currentlyEditing.set(true);
    afterNextRender(
      () => {
        this.focusArea();
        this.host.nativeElement.scrollIntoView({ block: 'nearest' });
      },
      { injector: this.injector },
    );
  }

  protected async read(): Promise<void> {
    const { id } = this.shown();
    this.ready.set(false);
    this.failed.set(false);
    try {
      const strokes = id ? await this.noteDrawingService.strokesOf(id) : [];
      if (id === this.shown().id) {
        this.drawingBoardService.show(strokes);
        this.ready.set(true);
      }
    } catch {
      this.failed.set(id === this.shown().id);
    }
  }

  protected focusArea(): void {
    this.area()?.nativeElement.focus({ preventScroll: true });
  }

  protected startByKey(event: Event): void {
    if (!this.editing()) {
      event.preventDefault();
      this.start();
    }
  }

  protected press(event: PointerEvent): void {
    if (event.button) {
      return;
    }
    event.preventDefault();
    if (!this.editing()) {
      this.start();
      return;
    }
    this.focusArea();
    this.area()?.nativeElement.setPointerCapture(event.pointerId);
    this.pressed = true;
    this.drawingBoardService.begin(this.spotOf(event));
  }

  protected move(event: PointerEvent): void {
    if (this.pressed) {
      const moves = [...event.getCoalescedEvents(), event];
      this.drawingBoardService.extend(moves.map((move) => this.spotOf(move)));
    }
  }

  protected release(): void {
    if (this.pressed) {
      this.pressed = false;
      this.keepWhen(this.drawingBoardService.end());
    }
  }

  protected undo(): void {
    this.keepWhen(this.drawingBoardService.undo());
    this.focusArea();
  }

  protected redo(): void {
    this.keepWhen(this.drawingBoardService.redo());
    this.focusArea();
  }

  protected finish(byKey: boolean): void {
    if (this.editing()) {
      this.release();
      this.currentlyEditing.set(false);
      this.finished.emit({ empty: !this.drawingBoardService.strokes().length, byKey });
    }
  }

  protected finishOutside({ target }: Event): void {
    if (!this.host.nativeElement.contains(target as Node)) {
      this.finish(false);
    }
  }

  protected useKey(event: KeyboardEvent): void {
    if (!this.editing()) {
      return;
    }
    const key = event.key.toLowerCase();
    const withControl = event.ctrlKey || event.metaKey;
    if (key === 'escape') {
      this.take(event);
      this.finish(true);
    } else if (withControl && (key === 'y' || (key === 'z' && event.shiftKey))) {
      this.take(event);
      this.redo();
    } else if (withControl && key === 'z') {
      this.take(event);
      this.undo();
    }
  }

  protected grab(event: PointerEvent): void {
    event.preventDefault();
    (event.target as HTMLElement).setPointerCapture(event.pointerId);
    this.grabbed = { at: event.clientY, height: this.shown().height };
  }

  protected stretch({ clientY }: PointerEvent): void {
    const { grabbed } = this;
    if (grabbed) {
      const height = grabbed.height + (clientY - grabbed.at) * this.scale();
      this.shown.update(({ id }) => ({ id, height: this.allowed(height) }));
    }
  }

  protected letGo(): void {
    if (this.grabbed) {
      this.grabbed = null;
      this.changed.emit(this.shown());
    }
  }

  protected step(event: Event, direction: number): void {
    event.preventDefault();
    this.shown.update(({ id, height }) => ({
      id,
      height: this.allowed(height + direction * HEIGHT_STEP),
    }));
    this.changed.emit(this.shown());
  }

  private keepWhen(changed: boolean): void {
    if (changed) {
      const strokes = this.drawingBoardService.strokes();
      const id = strokes.length ? this.noteDrawingService.keep(strokes) : '';
      this.shown.update(({ height }) => ({ id, height }));
      this.changed.emit(this.shown());
    }
  }

  private take(event: Event): void {
    event.preventDefault();
    event.stopPropagation();
  }

  private scale(): number {
    const width = this.paper()?.nativeElement.getBoundingClientRect().width;
    return width ? DRAWING_WIDTH / width : 1;
  }

  private spotOf({ clientX, clientY }: PointerEvent): Point {
    const box = this.paper()?.nativeElement.getBoundingClientRect();
    const scale = this.scale();
    return {
      x: this.rounded((clientX - (box?.left ?? 0)) * scale),
      y: this.rounded((clientY - (box?.top ?? 0)) * scale),
    };
  }

  private rounded(value: number): number {
    return Math.round(value * 10) / 10;
  }

  private allowed(height: number): number {
    const lowest = this.drawingShapeService.lowestOf(this.drawingBoardService.strokes());
    const wanted = Math.min(GREATEST_HEIGHT, height);
    return Math.round(Math.max(LOWEST_HEIGHT, lowest, wanted));
  }
}
