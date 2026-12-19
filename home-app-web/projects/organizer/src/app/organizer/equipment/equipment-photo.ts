import { ChangeDetectionStrategy, Component, input, linkedSignal } from '@angular/core';
import { AppIcon } from '@home-app/shell';

@Component({
  selector: 'app-equipment-photo',
  imports: [AppIcon],
  template: `
    @if (address(); as url) {
      <img [src]="url" alt="" (error)="address.set('')" />
    } @else {
      <app-icon name="plug" />
    }
  `,
  host: { class: 'equipment-photo', '[class.none]': '!address()' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class EquipmentPhotoView {
  readonly url = input.required<string>();
  protected readonly address = linkedSignal(() => this.url());
}
