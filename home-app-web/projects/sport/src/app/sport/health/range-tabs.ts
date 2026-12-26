import { ChangeDetectionStrategy, Component, model } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { HEALTH_RANGES, HealthRange } from './health-range.service';

@Component({
  selector: 'app-range-tabs',
  imports: [TranslocoDirective],
  template: `
    <div class="seg" role="group" *transloco="let t" [attr.aria-label]="t('sport.range.title')">
      @for (range of ranges; track range) {
        <button
          type="button"
          [attr.data-testid]="'range-' + range"
          [attr.aria-pressed]="value() === range"
          (click)="value.set(range)"
        >
          {{ t('sport.range.' + range) }}
        </button>
      }
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RangeTabs {
  readonly value = model.required<HealthRange>();

  protected readonly ranges = HEALTH_RANGES;
}
