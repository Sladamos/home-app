import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FlatTextService } from '../score/flat-text.service';
import { ColourField } from './colour-field';
import { FURNITURE_SIDES } from './own-furniture-form';
import { PlanActionService } from './plan-action.service';
import { PlanChangeService, SMALLEST_ROOM } from './plan-change.service';
import { PlanEditorService } from './plan-editor.service';
import { PlanGeometryService } from './plan-geometry.service';
import {
  FloorKind,
  FurnitureSize,
  PlanItem,
  PlanOpening,
  PlanProblem,
  PlanRoom,
} from './plan-models';
import { PlanToolService } from './plan-tool.service';

const FLOORS: readonly FloorKind[] = ['WOOD', 'TILE'];
const ROOM_SIDES = ['width', 'length'] as const;
const LARGEST_FURNITURE = 1000;
const LARGEST_ROOM = 5000;
const SHORTEST_OPENING = 30;

@Component({
  selector: 'app-plan-details',
  imports: [AppIcon, ColourField, TranslocoDirective],
  templateUrl: './plan-details.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PlanDetails {
  private readonly planEditorService = inject(PlanEditorService);
  private readonly planChangeService = inject(PlanChangeService);
  private readonly planGeometryService = inject(PlanGeometryService);
  private readonly flatTextService = inject(FlatTextService);
  protected readonly planToolService = inject(PlanToolService);
  protected readonly planActionService = inject(PlanActionService);

  protected readonly sides = FURNITURE_SIDES;
  protected readonly roomSides = ROOM_SIDES;
  protected readonly floors = FLOORS;
  protected readonly problems = computed(() =>
    this.planGeometryService.problems(this.planEditorService.layout()),
  );
  protected readonly area = computed(() => {
    const size = this.planGeometryService.squareMetres(this.planEditorService.layout());
    return this.flatTextService.squareMetres(Math.round(size * 10) / 10);
  });

  protected namesOf({ items }: PlanProblem) {
    const [first, second] = items;
    return { first: first.name, second: second?.name ?? '' };
  }

  protected changeItem(item: PlanItem, change: Partial<PlanItem>): void {
    const layout = this.planEditorService.layout();
    this.planEditorService.change(this.planChangeService.withItem(layout, { ...item, ...change }));
  }

  protected changeRoom(room: PlanRoom, change: Partial<PlanRoom>): void {
    const layout = this.planEditorService.layout();
    this.planEditorService.change(this.planChangeService.withRoom(layout, { ...room, ...change }));
  }

  protected nameFrom(input: HTMLInputElement, name: string): string {
    const typed = input.value.trim() || name;
    input.value = typed;
    return typed;
  }

  protected paint(item: PlanItem, colour: string): void {
    this.changeItem(item, { color: item.color === colour ? '' : colour });
  }

  protected resizeItem(item: PlanItem, side: keyof FurnitureSize, input: HTMLInputElement): void {
    const value = this.sizeFrom(input, { now: item.size[side], from: 1, to: LARGEST_FURNITURE });
    const size = { ...item.size, [side]: value };
    const layout = this.planEditorService.layout();
    const place = this.planGeometryService.settled(layout, { ...item, size }, item.place);
    this.changeItem(item, { size, place });
  }

  protected resizeRoom(room: PlanRoom, side: 'width' | 'length', input: HTMLInputElement): void {
    const limits = { now: room.area[side], from: SMALLEST_ROOM, to: LARGEST_ROOM };
    this.changeRoom(room, { area: { ...room.area, [side]: this.sizeFrom(input, limits) } });
  }

  protected resizeOpening(opening: PlanOpening, input: HTMLInputElement): void {
    const layout = this.planEditorService.layout();
    const wall = this.planGeometryService.wallUnder(layout, opening);
    if (wall) {
      const { span } = opening;
      const start = wall.direction === 'HORIZONTAL' ? span.x : span.y;
      const limits = { now: span.length, from: SHORTEST_OPENING, to: wall.to - start };
      const length = this.sizeFrom(input, limits);
      this.planEditorService.change(
        this.planChangeService.withOpening(layout, { ...opening, span: { ...span, length } }),
      );
    }
  }

  private sizeFrom(
    input: HTMLInputElement,
    { now, from, to }: { readonly now: number; readonly from: number; readonly to: number },
  ): number {
    const typed = Math.round(input.valueAsNumber) || now;
    const value = Math.min(to, Math.max(from, typed));
    input.value = String(value);
    return value;
  }
}
