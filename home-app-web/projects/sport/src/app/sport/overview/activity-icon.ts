import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { ActivityKind } from './overview-stats.service';

@Component({
  selector: 'app-activity-icon',
  template: `
    <svg
      viewBox="0 0 24 24"
      fill="none"
      stroke="currentColor"
      stroke-width="2"
      stroke-linecap="round"
      stroke-linejoin="round"
      aria-hidden="true"
    >
      @switch (kind()) {
        @case ('SWIM') {
          <circle cx="16" cy="6" r="2" />
          <path
            d="M3 14l5-4 3 3 4-3M2 18c2 0 2-1.5 4-1.5S8 18 10 18s2-1.5 4-1.5 2 1.5 4 1.5 2-1.5 4-1.5"
          />
        }
        @case ('GYM') {
          <path d="M6 6v12M18 6v12M3 9v6M21 9v6M6 12h12" />
        }
        @case ('HIKE') {
          <path d="M2 20l7-12 4 6 3-4 6 10z" />
        }
        @case ('RIDE') {
          <circle cx="5.5" cy="17" r="3.5" />
          <circle cx="18.5" cy="17" r="3.5" />
          <path d="M5.5 17l4-8h5l4 8M9.5 9l3 8M14 6h2" />
        }
        @case ('SAIL') {
          <path d="M12 3v13M12 3l7 11h-7M12 6l-6 8h6M3 18c3 2.5 15 2.5 18 0" />
        }
      }
    </svg>
  `,
  styles: `
    :host {
      display: inline-grid;
      width: 20px;
      height: 20px;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ActivityIcon {
  readonly kind = input.required<ActivityKind>();
}
