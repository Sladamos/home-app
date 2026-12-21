import { Injectable, inject } from '@angular/core';
import { PlanChangeService } from './plan-change.service';
import { PlanEditorService } from './plan-editor.service';
import { PlanGeometryService } from './plan-geometry.service';
import { FurnitureModel, PlanItem, Point } from './plan-models';
import { PlanToolService } from './plan-tool.service';

@Injectable({ providedIn: 'root' })
export class PlanActionService {
  private readonly planEditorService = inject(PlanEditorService);
  private readonly planToolService = inject(PlanToolService);
  private readonly planChangeService = inject(PlanChangeService);
  private readonly planGeometryService = inject(PlanGeometryService);

  add(model: FurnitureModel): void {
    this.put(this.planChangeService.newItem(model, { x: 0, y: 0 }));
  }

  copy(): void {
    const item = this.planToolService.item();
    if (item) {
      this.put({ ...item, id: crypto.randomUUID() });
    }
  }

  turn(): void {
    const item = this.planToolService.item();
    if (item) {
      const layout = this.planEditorService.layout();
      this.planEditorService.change(this.planChangeService.withItemTurned(layout, item.id));
    }
  }

  move({ x, y }: Point): void {
    const item = this.planToolService.item();
    if (item) {
      const place = { ...item.place, x: item.place.x + x, y: item.place.y + y };
      const layout = this.planEditorService.layout();
      this.planEditorService.change(this.planChangeService.withItem(layout, { ...item, place }));
    }
  }

  remove(): void {
    const picked = this.planToolService.picked();
    if (picked) {
      this.planToolService.pick(null);
      const layout = this.planEditorService.layout();
      this.planEditorService.change(this.planChangeService.without(layout, picked.id));
    }
  }

  private put(item: PlanItem): void {
    const layout = this.planEditorService.layout();
    const place = this.planGeometryService.freePlace(layout, item);
    this.planEditorService.change({ ...layout, items: [...layout.items, { ...item, place }] });
    this.planToolService.pickItem(item.id);
  }
}
