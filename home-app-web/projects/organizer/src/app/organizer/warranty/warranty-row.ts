import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { ShownWarrantyService } from './shown-warranty.service';
import { Warranty } from './warranty-models';
import { WarrantyTextService } from './warranty-text.service';

@Component({
  selector: 'app-warranty-row',
  imports: [TranslocoDirective],
  template: `
    <button
      type="button"
      class="warranty-row"
      data-testid="warranty"
      [class.over]="shownWarrantyService.isOver(warranty())"
      [class.soon]="shownWarrantyService.endsSoon(warranty())"
      (click)="organizerDialogService.openWarranty(warranty().id)"
      *transloco="let t"
    >
      <span>
        <b>{{ warranty().name }}</b>
        @if (warranty().shop) {
          <small>{{ warranty().shop }}</small>
        }
      </span>
      <span class="end">
        <strong>{{
          t('organizer.warranty.until', {
            day: localFormatService.longDate(warranty().validUntil),
          })
        }}</strong>
        <small>{{ warrantyTextService.left(warranty().validUntil) }}</small>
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
export class WarrantyRow {
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly shownWarrantyService = inject(ShownWarrantyService);
  protected readonly warrantyTextService = inject(WarrantyTextService);
  protected readonly localFormatService = inject(LocalFormatService);

  readonly warranty = input.required<Warranty>();
}
