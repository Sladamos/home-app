import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { FurnitureModel } from './plan-models';
import { PlanDrawingService } from './plan-drawing.service';

@Component({
  // eslint-disable-next-line @angular-eslint/component-selector
  selector: 'g[app-furniture-symbol]',
  template: `
    @for (shape of shapes(); track $index) {
      <svg:path [attr.d]="shape.d" [attr.class]="shape.paint" />
    }
  `,
  host: {
    class: 'fur',
    '[class.coloured]': '!!furniture().color',
    '[style.--own]': 'furniture().color || null',
  },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FurnitureSymbol {
  private readonly planDrawingService = inject(PlanDrawingService);

  readonly furniture = input.required<Pick<FurnitureModel, 'look' | 'size' | 'color'>>();

  protected readonly shapes = computed(() => this.planDrawingService.symbolOf(this.furniture()));
}
