import { ChangeDetectionStrategy, Component, computed, inject, input, model } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { WarrantyService } from '../warranty/warranty.service';
import { EquipmentService } from './equipment.service';

@Component({
  selector: 'app-pinned-warranties-field',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @for (warranty of pinned(); track warranty.id) {
        <div class="pinned" data-testid="pinned-warranty">
          <span>
            {{ warranty.name
            }}<small>{{
              t('organizer.warranty.until', {
                day: localFormatService.longDate(warranty.validUntil),
              })
            }}</small>
          </span>
          <button
            type="button"
            data-testid="unpin-warranty"
            [attr.aria-label]="t('organizer.equipment.unpin', { name: warranty.name })"
            [attr.title]="t('organizer.equipment.unpin', { name: warranty.name })"
            (click)="unpin(warranty.id)"
          >
            <app-icon name="close" />
          </button>
        </div>
      }
      @if (free().length) {
        <select
          #choice
          class="in"
          data-testid="pin-warranty"
          [attr.aria-label]="t('organizer.equipment.pin')"
          (change)="pin(choice)"
        >
          <option value="">{{ t('organizer.equipment.pin') }}…</option>
          @for (warranty of free(); track warranty.id) {
            <option [value]="warranty.id">{{ warranty.name }}</option>
          }
        </select>
      } @else if (!pinned().length) {
        <span class="hint" data-testid="no-free-warranties">{{
          t('organizer.equipment.noFreeWarranties')
        }}</span>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PinnedWarrantiesField {
  private readonly warrantyService = inject(WarrantyService);
  private readonly equipmentService = inject(EquipmentService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly equipmentId = input.required<string | null>();
  readonly value = model.required<readonly string[]>();

  private readonly sorted = computed(() =>
    [...this.warrantyService.warranties()].sort((first, second) =>
      first.name.localeCompare(second.name, 'pl'),
    ),
  );
  protected readonly pinned = computed(() =>
    this.sorted().filter(({ id }) => this.value().includes(id)),
  );
  protected readonly free = computed(() =>
    this.sorted().filter(
      ({ id, equipmentId }) =>
        !this.value().includes(id) &&
        (equipmentId === this.equipmentId() || !this.equipmentService.equipmentOf(equipmentId)),
    ),
  );

  protected pin(choice: HTMLSelectElement): void {
    const { value } = choice;
    choice.value = '';
    if (value) {
      this.value.update((ids) => [...ids, value]);
    }
  }

  protected unpin(id: string): void {
    this.value.update((ids) => ids.filter((pinned) => pinned !== id));
  }
}
