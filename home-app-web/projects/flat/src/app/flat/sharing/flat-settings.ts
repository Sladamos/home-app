import { ChangeDetectionStrategy, Component } from '@angular/core';
import { FlatSharingBox } from './flat-sharing-box';

@Component({
  selector: 'app-flat-settings',
  imports: [FlatSharingBox],
  template: `
    @defer (on immediate) {
      <app-flat-sharing-box />
    }
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlatSettings {}
