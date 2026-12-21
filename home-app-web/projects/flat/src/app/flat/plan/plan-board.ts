import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  afterNextRender,
  computed,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { FlatTextService } from '../score/flat-text.service';
import { FurnitureSymbol } from './furniture-symbol';
import { Handle, PlanChangeService } from './plan-change.service';
import { PlanDrag, PlanDragService } from './plan-drag.service';
import { PlanDrawingService } from './plan-drawing.service';
import { PlanEditorService } from './plan-editor.service';
import { PlanGeometryService } from './plan-geometry.service';
import { PlanMeasureService } from './plan-measure.service';
import { Box, PlanRoom, Point } from './plan-models';
import { PlanToolService } from './plan-tool.service';

const MARGIN = 70;
const CARRY_DISTANCE = 6;
const HANDLE = 18;
const HIT = 24;
const HANDLES: readonly Handle[] = [
  { x: 0, y: 0 },
  { x: 0.5, y: 0 },
  { x: 1, y: 0 },
  { x: 1, y: 0.5 },
  { x: 1, y: 1 },
  { x: 0.5, y: 1 },
  { x: 0, y: 1 },
  { x: 0, y: 0.5 },
];

@Component({
  selector: 'app-plan-board',
  imports: [FurnitureSymbol, TranslocoDirective],
  templateUrl: './plan-board.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  host: {
    '(document:pointermove)': 'move($event)',
    '(document:pointerup)': 'drop()',
    '(document:pointercancel)': 'drop()',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PlanBoard {
  private readonly planGeometryService = inject(PlanGeometryService);
  private readonly planMeasureService = inject(PlanMeasureService);
  private readonly planChangeService = inject(PlanChangeService);
  private readonly planEditorService = inject(PlanEditorService);
  protected readonly planDragService = inject(PlanDragService);
  protected readonly planDrawingService = inject(PlanDrawingService);
  protected readonly planToolService = inject(PlanToolService);
  protected readonly flatTextService = inject(FlatTextService);

  private readonly board = viewChild<ElementRef<SVGSVGElement>>('board');
  private readonly boardSize = signal({ width: 1, height: 1 });
  private readonly heldFrame = signal<Box | null>(null);
  private drag: PlanDrag | null = null;

  protected readonly layout = this.planEditorService.layout;
  protected readonly picture = computed(() => {
    const { picture } = this.layout();
    return picture?.shown ? picture : null;
  });
  protected readonly items = computed(() => this.planDrawingService.rugsFirst(this.layout()));
  protected readonly walls = computed(() => this.planDrawingService.wallsOf(this.layout()));
  protected readonly handles = HANDLES;
  protected readonly handleSize = HANDLE;
  private readonly frame = computed(() => this.heldFrame() ?? this.wholeFrame());
  protected readonly viewBox = computed(() => this.planDrawingService.viewBoxOf(this.frame()));
  protected readonly unit = computed(() => {
    const { left, top, right, bottom } = this.frame();
    const { width, height } = this.boardSize();
    return Math.max((right - left) / width, (bottom - top) / height);
  });
  protected readonly wrongItems = computed(
    () =>
      new Set(
        this.planGeometryService
          .problems(this.layout())
          .flatMap(({ items }) => items.map(({ id }) => id)),
      ),
  );
  protected readonly openings = computed(() =>
    this.layout()
      .openings.filter((opening) => this.planGeometryService.wallUnder(this.layout(), opening))
      .map(({ id, span: { direction, x, y, length } }) =>
        direction === 'HORIZONTAL'
          ? { id, x, y: y - HIT / 2, width: length, height: HIT }
          : { id, x: x - HIT / 2, y, width: HIT, height: length },
      ),
  );
  protected readonly dimensions = computed(() => {
    const layout = this.layout();
    const item = this.planToolService.item();
    const room = this.planToolService.room();
    return [
      ...this.planMeasureService.whole(layout),
      ...(room ? this.planMeasureService.room(room) : []),
      ...(item ? this.planMeasureService.item(layout, item) : []),
    ];
  });
  protected readonly selection = computed(() => {
    const item = this.planToolService.item();
    if (!item) {
      return null;
    }
    const { left, top, right, bottom } = this.planGeometryService.footprint(item);
    return { x: left - 4, y: top - 4, width: right - left + 8, height: bottom - top + 8 };
  });
  protected readonly line = computed(() => {
    const line = this.planDragService.line() ?? this.planToolService.measured();
    return line ? `M${line.from.x} ${line.from.y}L${line.to.x} ${line.to.y}` : null;
  });

  constructor() {
    const resized = new ResizeObserver(([{ contentRect }]) =>
      this.boardSize.set({
        width: Math.max(1, contentRect.width),
        height: Math.max(1, contentRect.height),
      }),
    );
    afterNextRender(() => {
      const board = this.board()?.nativeElement;
      if (board) {
        resized.observe(board);
      }
    });
    inject(DestroyRef).onDestroy(() => {
      resized.disconnect();
      this.drop();
    });
  }

  protected grab(event: PointerEvent): void {
    const board = this.board()?.nativeElement;
    if (!board || event.button !== 0) {
      return;
    }
    event.preventDefault();
    board.focus({ preventScroll: true });
    const point = this.pointOf(event, board);
    const target = (event.target as Element).closest<SVGElement>('[data-part], [data-handle]');
    this.heldFrame.set(this.wholeFrame());
    this.drag = this.dragFrom(point, target);
    if (!this.drag) {
      this.heldFrame.set(null);
    }
  }

  protected move(event: PointerEvent): void {
    const board = this.board()?.nativeElement;
    if (!board) {
      return;
    }
    const carried = this.planToolService.carried();
    if (carried && !this.drag && this.reaches(board, event, carried.from)) {
      this.heldFrame.set(this.wholeFrame());
      this.drag = this.planDragService.newItem(carried.model, this.pointOf(event, board));
    }
    this.drag?.move(this.pointOf(event, board));
  }

  protected drop(): void {
    this.planToolService.carried.set(null);
    const { drag } = this;
    this.drag = null;
    drag?.drop();
    this.heldFrame.set(null);
  }

  protected areaOf(room: PlanRoom): string {
    const size = this.planGeometryService.squareMetres({ rooms: [room] });
    return this.flatTextService.squareMetres(Math.round(size * 10) / 10);
  }

  private dragFrom(point: Point, target: SVGElement | null): PlanDrag | null {
    const tool = this.planToolService.tool();
    const layout = this.layout();
    const { part = '', handle } = target?.dataset ?? {};
    switch (tool) {
      case 'SCALE':
        return this.planDragService.measure(point);
      case 'ROOM':
        return this.planDragService.drawRoom(point);
      case 'DOOR':
      case 'WINDOW': {
        const opening = this.planChangeService.openingAt(layout, tool, point);
        if (opening) {
          this.planToolService.take(null);
          this.planEditorService.change({
            ...layout,
            openings: [...layout.openings, opening],
          });
          this.planToolService.pick(opening.id);
        }
        return null;
      }
      case null:
        return handle ? this.pull(HANDLES[Number(handle)]) : this.pickAndDrag(part, point);
    }
  }

  private pull(handle: Handle): PlanDrag | null {
    const room = this.planToolService.room();
    return room ? this.planDragService.handle(room, handle) : null;
  }

  private pickAndDrag(partId: string, point: Point): PlanDrag | null {
    this.planToolService.pick(partId || null);
    const item = this.planToolService.item();
    const room = this.planToolService.room();
    const opening = this.planToolService.opening();
    if (item) {
      return this.planDragService.item(item, point);
    }
    if (room) {
      return this.planDragService.room(room, point);
    }
    return opening ? this.planDragService.opening(opening, point) : null;
  }

  private wholeFrame(): Box {
    const frame = this.planDrawingService.frameOf(this.layout(), MARGIN);
    const picture = this.picture();
    if (!picture) {
      return frame;
    }
    const { x, y, width, length } = picture.area;
    const own = { left: x, top: y, right: x + width, bottom: y + length };
    return this.layout().rooms.length === 0
      ? own
      : {
          left: Math.min(frame.left, own.left),
          top: Math.min(frame.top, own.top),
          right: Math.max(frame.right, own.right),
          bottom: Math.max(frame.bottom, own.bottom),
        };
  }

  private reaches(board: Element, { clientX, clientY }: PointerEvent, from: Point): boolean {
    const { left, top, right, bottom } = board.getBoundingClientRect();
    const inside = clientX > left && clientX < right && clientY > top && clientY < bottom;
    return inside && Math.hypot(clientX - from.x, clientY - from.y) > CARRY_DISTANCE;
  }

  private pointOf({ clientX, clientY }: PointerEvent, board: SVGSVGElement): Point {
    const { x, y } = new DOMPoint(clientX, clientY).matrixTransform(
      board.getScreenCTM()?.inverse(),
    );
    return { x, y };
  }
}
