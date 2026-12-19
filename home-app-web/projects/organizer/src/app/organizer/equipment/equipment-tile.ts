import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { AppIcon, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { ShownWarrantyService } from '../warranty/shown-warranty.service';
import { Equipment } from './equipment-models';
import { EquipmentPhotoView } from './equipment-photo';
import { ShownEquipmentService } from './shown-equipment.service';

@Component({
  selector: 'app-equipment-tile',
  imports: [AppIcon, EquipmentPhotoView, TranslocoDirective],
  template: `
    <button
      type="button"
      class="equipment-tile"
      data-testid="equipment"
      (click)="organizerDialogService.openEquipment(equipment().id)"
      *transloco="let t"
    >
      <app-equipment-photo [url]="equipment().photo?.url ?? ''" />
      <span class="equipment-text">
        <b>{{ equipment().name }}</b>
        @if (equipment().model) {
          <small>{{ equipment().model }}</small>
        }
        @if (warranty(); as warranty) {
          <small class="lasting" [class.soon]="shownWarrantyService.endsSoon(warranty)">
            <app-icon name="shield" />{{
              t('organizer.warranty.until', {
                day: localFormatService.longDate(warranty.validUntil),
              })
            }}
          </small>
        }
      </span>
    </button>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EquipmentTile {
  private readonly shownEquipmentService = inject(ShownEquipmentService);
  protected readonly shownWarrantyService = inject(ShownWarrantyService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly equipment = input.required<Equipment>();
  protected readonly warranty = computed(() =>
    this.shownEquipmentService.lastingWarrantyOf(this.equipment().id),
  );
}
