import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TrackPoint } from '../data/sport-models';

const SIZE = 100;
const MARGIN = 6;

@Component({
  selector: 'app-trail-shape',
  template: `
    <svg [attr.viewBox]="'0 0 ' + size + ' ' + size" aria-hidden="true">
      @if (path(); as drawn) {
        <path [attr.d]="drawn" />
      }
    </svg>
  `,
  host: { class: 'trail-shape' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TrailShape {
  readonly points = input<readonly TrackPoint[]>([]);
  protected readonly size = SIZE;

  protected readonly path = computed(() => {
    const points = this.points();
    if (points.length < 2) {
      return null;
    }
    const middle = points.reduce((sum, point) => sum + point.latitude, 0) / points.length;
    const squeeze = Math.cos((middle * Math.PI) / 180);
    const xs = points.map((point) => point.longitude * squeeze);
    const ys = points.map((point) => point.latitude);
    const west = Math.min(...xs);
    const south = Math.min(...ys);
    const span = Math.max(Math.max(...xs) - west, Math.max(...ys) - south) || 1;
    const scale = (SIZE - 2 * MARGIN) / span;
    const xOffset = (SIZE - (Math.max(...xs) - west) * scale) / 2;
    const yOffset = (SIZE - (Math.max(...ys) - south) * scale) / 2;
    return xs
      .map((x, index) => {
        const left = (x - west) * scale + xOffset;
        const top = SIZE - ((ys[index] - south) * scale + yOffset);
        return `${index ? 'L' : 'M'}${left.toFixed(1)},${top.toFixed(1)}`;
      })
      .join(' ');
  });
}
