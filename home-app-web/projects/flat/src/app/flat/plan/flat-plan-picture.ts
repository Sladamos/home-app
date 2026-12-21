import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { FurnitureSymbol } from './furniture-symbol';
import { PlanDrawingService } from './plan-drawing.service';
import { PlanLayout } from './plan-models';

const MARGIN = 20;

@Component({
  selector: 'app-flat-plan-picture',
  imports: [FurnitureSymbol],
  template: `
    <svg class="plan mini" aria-hidden="true" [attr.viewBox]="viewBox()">
      @for (room of layout().rooms; track room.id) {
        <rect
          class="floor"
          [class.tile]="room.floor === 'TILE'"
          [attr.x]="room.area.x"
          [attr.y]="room.area.y"
          [attr.width]="room.area.width"
          [attr.height]="room.area.length"
        />
      }
      @for (item of items(); track item.id) {
        <g
          app-furniture-symbol
          [furniture]="item"
          [attr.transform]="planDrawingService.placeOf(item)"
        />
      }
      @for (wall of walls(); track $index) {
        <path [attr.d]="wall.d" [attr.class]="wall.paint" />
      }
    </svg>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlatPlanPicture {
  protected readonly planDrawingService = inject(PlanDrawingService);

  readonly layout = input.required<PlanLayout>();

  protected readonly items = computed(() => this.planDrawingService.rugsFirst(this.layout()));
  protected readonly walls = computed(() => this.planDrawingService.wallsOf(this.layout()));
  protected readonly viewBox = computed(() =>
    this.planDrawingService.viewBoxOf(this.planDrawingService.frameOf(this.layout(), MARGIN)),
  );
}
