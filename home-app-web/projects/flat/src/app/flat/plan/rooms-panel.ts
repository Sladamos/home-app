import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  effect,
  inject,
  viewChild,
} from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FlatTextService } from '../score/flat-text.service';
import { PlanChangeService } from './plan-change.service';
import { PlanEditorService } from './plan-editor.service';
import { PlanGeometryService } from './plan-geometry.service';
import { PlanRoom } from './plan-models';
import { PlanPictureService } from './plan-picture.service';
import { PlanTool, PlanToolService } from './plan-tool.service';

const TOOLS = [
  { tool: 'ROOM', icon: 'room' },
  { tool: 'DOOR', icon: 'door' },
  { tool: 'WINDOW', icon: 'window' },
] as const;
const SHORTEST_WALL = 20;
const LONGEST_WALL = 5000;

@Component({
  selector: 'app-rooms-panel',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="tools">
        @for (option of tools; track option.tool) {
          <button
            type="button"
            class="btn"
            [attr.data-testid]="'tool-' + option.tool"
            [attr.aria-pressed]="planToolService.tool() === option.tool"
            (click)="toggle(option.tool)"
          >
            <app-icon [name]="option.icon" />{{ t('flat.plan.tool.' + option.tool) }}
          </button>
        }
        @if (planEditorService.layout().picture; as picture) {
          <button
            type="button"
            class="btn"
            data-testid="tool-SCALE"
            [attr.aria-pressed]="planToolService.tool() === 'SCALE'"
            (click)="toggle('SCALE')"
          >
            <app-icon name="ruler" />{{ t('flat.plan.tool.SCALE') }}
          </button>
          <button
            type="button"
            class="btn"
            data-testid="toggle-picture"
            [attr.aria-pressed]="picture.shown"
            (click)="planPictureService.toggle()"
          >
            <app-icon name="image" />{{ t('flat.plan.pictureShown') }}
          </button>
          <button
            type="button"
            class="btn"
            data-testid="remove-picture"
            (click)="planPictureService.remove()"
          >
            <app-icon name="trash" />{{ t('flat.plan.removePicture') }}
          </button>
        }
      </div>
      @if (planToolService.measured()) {
        <form class="pair" (submit)="scale($event)">
          <label class="property">
            {{ t('flat.plan.wallLength') }}
            <input #length type="number" min="20" max="5000" data-testid="wall-length" />
          </label>
          <button type="submit" class="btn primary" data-testid="wall-length-save">
            {{ t('flat.save') }}
          </button>
        </form>
      } @else if (planToolService.tool(); as tool) {
        <p class="tip" role="status">{{ t('flat.plan.tip.' + tool) }}</p>
      }
      @if (planEditorService.layout().rooms.length) {
        <h4>{{ t('flat.plan.rooms') }}</h4>
        @for (room of planEditorService.layout().rooms; track room.id) {
          <button
            type="button"
            class="room-row"
            data-testid="room-row"
            [attr.aria-pressed]="planToolService.room()?.id === room.id"
            (click)="pick(room)"
          >
            <span>{{ room.name }}</span>
            <b>{{ areaOf(room) }}</b>
          </button>
        }
      }
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RoomsPanel {
  protected readonly planEditorService = inject(PlanEditorService);
  protected readonly planToolService = inject(PlanToolService);
  protected readonly planPictureService = inject(PlanPictureService);
  private readonly planChangeService = inject(PlanChangeService);
  private readonly planGeometryService = inject(PlanGeometryService);
  private readonly flatTextService = inject(FlatTextService);

  private readonly lengthField = viewChild<ElementRef<HTMLInputElement>>('length');
  protected readonly tools = TOOLS;

  constructor() {
    effect(() => this.lengthField()?.nativeElement.focus());
  }

  protected toggle(tool: PlanTool): void {
    this.planToolService.take(this.planToolService.tool() === tool ? null : tool);
  }

  protected pick({ id }: PlanRoom): void {
    this.planToolService.take(null);
    this.planToolService.pick(id);
  }

  protected areaOf(room: PlanRoom): string {
    const size = this.planGeometryService.squareMetres({ rooms: [room] });
    return this.flatTextService.squareMetres(Math.round(size * 10) / 10);
  }

  protected scale(event: Event): void {
    event.preventDefault();
    const field = this.lengthField()?.nativeElement;
    const line = this.planToolService.measured();
    const length = field?.valueAsNumber ?? 0;
    if (line && length >= SHORTEST_WALL && length <= LONGEST_WALL) {
      const layout = this.planEditorService.layout();
      this.planEditorService.change(this.planChangeService.withPictureScaled(layout, line, length));
      this.planToolService.take(layout.rooms.length === 0 ? 'ROOM' : null);
    } else {
      field?.focus();
    }
  }
}
