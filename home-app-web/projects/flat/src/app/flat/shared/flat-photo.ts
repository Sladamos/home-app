import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { AppIcon } from '@home-app/shell';
import { Flat } from '../data/flat-models';

@Component({
  selector: 'app-flat-photo',
  imports: [AppIcon],
  template: `
    @if (url(); as address) {
      <img alt="" loading="lazy" [src]="address" />
    } @else {
      <span class="no-photo"><app-icon name="image" /></span>
    }
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlatPhoto {
  readonly flat = input.required<Flat>();

  protected readonly url = computed(() => {
    const [first] = this.flat().photoIds;
    return first ? `/api/flat/photos/${first}` : null;
  });
}
