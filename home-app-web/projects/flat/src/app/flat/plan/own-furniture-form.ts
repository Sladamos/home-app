import { ChangeDetectionStrategy, Component, inject, output, signal } from '@angular/core';
import { A11yModule } from '@angular/cdk/a11y';
import { TranslocoDirective } from '@jsverse/transloco';
import { FlatService } from '../data/flat.service';
import { ColourField } from './colour-field';
import { FURNITURE_COLOURS, OWN_LOOKS } from './furniture-catalogue';
import { PlanActionService } from './plan-action.service';
import { FurnitureModel, FurnitureSize } from './plan-models';

export const FURNITURE_SIDES = ['width', 'depth', 'height'] as const;
const SMALLEST = 1;
const LARGEST = 1000;

@Component({
  selector: 'app-own-furniture-form',
  imports: [A11yModule, ColourField, TranslocoDirective],
  template: `
    <form
      *transloco="let t"
      class="properties"
      novalidate
      data-testid="own-furniture-form"
      cdkTrapFocus
      [cdkTrapFocusAutoCapture]="true"
      (submit)="save($event)"
      (keydown.escape)="leave($event)"
    >
      <label class="property">
        {{ t('flat.plan.name') }}
        <input
          #name
          maxlength="60"
          autocomplete="off"
          cdkFocusInitial
          data-testid="own-name"
          [value]="draft().name"
          [attr.aria-invalid]="nameMissing()"
          (input)="typeName(name.value)"
        />
      </label>
      @if (nameMissing()) {
        <span class="msg" role="alert">{{ t('flat.plan.nameMissing') }}</span>
      }
      <div class="sizes">
        @for (side of sides; track side) {
          <label class="property">
            {{ t('flat.plan.size.' + side) }}
            <input
              #size
              type="number"
              min="1"
              max="1000"
              [attr.data-testid]="'own-' + side"
              [value]="draft().size[side]"
              (change)="resize(side, size)"
            />
          </label>
        }
      </div>
      <div class="switch" role="group" [attr.aria-label]="t('flat.plan.shape')">
        @for (look of looks; track look) {
          <button
            type="button"
            [attr.data-testid]="'look-' + look"
            [attr.aria-pressed]="look === draft().look"
            (click)="change({ look })"
          >
            {{ t('flat.plan.look.' + look) }}
          </button>
        }
      </div>
      <app-colour-field [value]="draft().color" (picked)="change({ color: $event })" />
      <div class="pair">
        <button type="button" class="btn" data-testid="own-cancel" (click)="closed.emit()">
          {{ t('app.cancel') }}
        </button>
        <button type="submit" class="btn primary" data-testid="own-save">
          {{ t('flat.add') }}
        </button>
      </div>
    </form>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class OwnFurnitureForm {
  private readonly flatService = inject(FlatService);
  private readonly planActionService = inject(PlanActionService);

  readonly closed = output();

  protected readonly sides = FURNITURE_SIDES;
  protected readonly looks = OWN_LOOKS;
  protected readonly nameMissing = signal(false);
  protected readonly draft = signal<FurnitureModel>({
    name: '',
    look: OWN_LOOKS[0],
    color: FURNITURE_COLOURS[0],
    size: { width: 80, depth: 60, height: 80 },
  });

  protected typeName(name: string): void {
    this.nameMissing.set(false);
    this.change({ name });
  }

  protected change(change: Partial<FurnitureModel>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected resize(side: keyof FurnitureSize, input: HTMLInputElement): void {
    const { size } = this.draft();
    const typed = Math.round(input.valueAsNumber);
    const value = Math.min(LARGEST, Math.max(SMALLEST, typed || size[side]));
    input.value = String(value);
    this.change({ size: { ...size, [side]: value } });
  }

  protected leave(event: Event): void {
    event.preventDefault();
    event.stopPropagation();
    this.closed.emit();
  }

  protected save(event: Event): void {
    event.preventDefault();
    const model = { ...this.draft(), name: this.draft().name.trim() };
    if (!model.name) {
      this.nameMissing.set(true);
      return;
    }
    this.flatService.saveOwnFurniture({ id: crypto.randomUUID(), ...model });
    this.closed.emit();
    this.planActionService.add(model);
  }
}
