import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Warranty } from './warranty-models';

@Component({
  selector: 'app-warranty-chip',
  imports: [TranslocoDirective],
  template: `
    <button
      type="button"
      class="task-chip warranty"
      data-testid="warranty-chip"
      [attr.title]="
        t('organizer.warranty.chipTitle', {
          name: warranty().name,
          day: localFormatService.longDate(warranty().validUntil),
        })
      "
      (click)="opened.emit()"
      *transloco="let t"
    >
      <span class="name">{{ t('organizer.warranty.named', { name: warranty().name }) }}</span>
    </button>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class WarrantyChip {
  protected readonly localFormatService = inject(LocalFormatService);

  readonly warranty = input.required<Warranty>();
  readonly opened = output();
}
