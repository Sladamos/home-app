import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { AppIcon, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { FlatService } from '../data/flat.service';
import { FURNITURE_GROUPS, FURNITURE_KINDS } from './furniture-catalogue';
import { FurnitureSymbol } from './furniture-symbol';
import { OwnFurnitureForm } from './own-furniture-form';
import { PlanActionService } from './plan-action.service';
import { FurnitureModel, OwnFurniture } from './plan-models';
import { PlanToolService } from './plan-tool.service';
import { ReadyLayoutService } from './ready-layout.service';

const OWN_GROUP = 'own';
const TILE_MARGIN = 6;

interface FurnitureTile {
  readonly key: string;
  readonly model: FurnitureModel;
  readonly own: OwnFurniture | null;
}

@Component({
  selector: 'app-furniture-panel',
  imports: [AppIcon, FurnitureSymbol, OwnFurnitureForm, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (addingOwn()) {
        <app-own-furniture-form (closed)="addingOwn.set(false)" />
      } @else {
        <button
          type="button"
          class="btn wide"
          data-testid="add-own-furniture"
          (click)="addingOwn.set(true)"
        >
          <app-icon name="plus" />{{ t('flat.plan.ownFurniture') }}
        </button>
        <input
          #search
          type="search"
          class="find"
          data-testid="find-furniture"
          [placeholder]="t('flat.plan.find')"
          [attr.aria-label]="t('flat.plan.find')"
          [value]="wanted()"
          (input)="wanted.set(search.value)"
        />
        @for (group of groups(); track group.name) {
          <h4>{{ t('flat.plan.group.' + group.name) }}</h4>
          <div class="catalogue">
            @for (tile of group.tiles; track tile.key) {
              <div class="tile">
                <button
                  type="button"
                  class="add"
                  data-testid="add-furniture"
                  [attr.data-kind]="tile.key"
                  [attr.title]="tile.model.name"
                  (pointerdown)="carry(tile.model, $event)"
                  (click)="planActionService.add(tile.model)"
                >
                  <svg class="plan" aria-hidden="true" [attr.viewBox]="viewBoxOf(tile.model)">
                    <g app-furniture-symbol [furniture]="tile.model" />
                  </svg>
                  <span>{{ tile.model.name }}</span>
                  <small>{{ tile.model.size.width }} × {{ tile.model.size.depth }}</small>
                </button>
                @if (tile.own; as own) {
                  <button
                    type="button"
                    class="forget"
                    data-testid="forget-furniture"
                    [attr.aria-label]="t('flat.plan.forget', { name: own.name })"
                    (click)="forget(own)"
                  >
                    <app-icon name="close" />
                  </button>
                }
              </div>
            }
          </div>
        } @empty {
          <p class="muted">{{ t('flat.plan.notFound') }}</p>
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
export class FurniturePanel {
  private readonly flatService = inject(FlatService);
  private readonly readyLayoutService = inject(ReadyLayoutService);
  private readonly planToolService = inject(PlanToolService);
  private readonly toastService = inject(ToastService);
  protected readonly planActionService = inject(PlanActionService);

  protected readonly addingOwn = signal(false);
  protected readonly wanted = signal('');
  protected readonly groups = computed(() => {
    const wanted = this.wanted().trim().toLocaleLowerCase();
    return [{ name: OWN_GROUP, tiles: this.ownTiles() }, ...this.kinds()]
      .map(({ name, tiles }) => ({
        name,
        tiles: tiles.filter(({ model }) => model.name.toLocaleLowerCase().includes(wanted)),
      }))
      .filter(({ tiles }) => tiles.length > 0);
  });

  private readonly ownTiles = computed<readonly FurnitureTile[]>(() =>
    this.flatService.ownFurniture().map((own) => ({ key: own.id, model: own, own })),
  );
  private readonly kinds = computed(() =>
    FURNITURE_GROUPS.map((name) => ({
      name,
      tiles: FURNITURE_KINDS.filter(({ group }) => group === name).map<FurnitureTile>((kind) => ({
        key: kind.kind,
        model: {
          name: this.readyLayoutService.furnitureName(kind.kind),
          look: kind.look,
          color: kind.color,
          size: kind.size,
        },
        own: null,
      })),
    })),
  );

  protected carry(model: FurnitureModel, { button, clientX, clientY }: PointerEvent): void {
    if (button === 0) {
      this.planToolService.carried.set({ model, from: { x: clientX, y: clientY } });
    }
  }

  protected forget(own: OwnFurniture): void {
    this.flatService.removeOwnFurniture(own.id);
    this.toastService.show({
      messageKey: 'flat.toast.furnitureRemoved',
      params: { name: own.name },
      undo: () => this.flatService.saveOwnFurniture(own),
    });
  }

  protected viewBoxOf({ size }: FurnitureModel): string {
    const half = Math.max(size.width, size.depth) / 2 + TILE_MARGIN;
    return `${-half} ${-half} ${2 * half} ${2 * half}`;
  }
}
