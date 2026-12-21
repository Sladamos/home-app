import { Injectable, computed, inject, signal } from '@angular/core';
import { MeasuredLine } from './plan-change.service';
import { PlanEditorService } from './plan-editor.service';
import { FurnitureModel, Point } from './plan-models';

export type PlanMode = 'items' | 'rooms';
export type PlanTool = 'ROOM' | 'DOOR' | 'WINDOW' | 'SCALE';

export interface CarriedFurniture {
  readonly model: FurnitureModel;
  readonly from: Point;
}

/** What is being done on the plan right now: the tool in hand and the part picked. */
@Injectable({ providedIn: 'root' })
export class PlanToolService {
  private readonly planEditorService = inject(PlanEditorService);

  private readonly currentMode = signal<PlanMode>('items');
  private readonly currentTool = signal<PlanTool | null>(null);
  private readonly pickedId = signal<string | null>(null);
  readonly measured = signal<MeasuredLine | null>(null);
  readonly carried = signal<CarriedFurniture | null>(null);

  readonly mode = this.currentMode.asReadonly();
  readonly tool = this.currentTool.asReadonly();
  readonly item = computed(() =>
    this.planEditorService.layout().items.find(({ id }) => id === this.pickedId()),
  );
  readonly room = computed(() =>
    this.planEditorService.layout().rooms.find(({ id }) => id === this.pickedId()),
  );
  readonly opening = computed(() =>
    this.planEditorService.layout().openings.find(({ id }) => id === this.pickedId()),
  );
  readonly picked = computed(() => this.item() ?? this.room() ?? this.opening() ?? null);

  reset(): void {
    this.use('items');
  }

  use(mode: PlanMode): void {
    this.currentMode.set(mode);
    this.take(null);
  }

  take(tool: PlanTool | null): void {
    this.currentTool.set(tool);
    this.measured.set(null);
    this.pickedId.set(null);
  }

  pick(id: string | null): void {
    this.pickedId.set(id);
  }

  pickItem(id: string): void {
    this.use('items');
    this.pick(id);
  }

  putDown(): boolean {
    const busy = this.currentTool() !== null || this.picked() !== null;
    this.take(null);
    return busy;
  }
}
