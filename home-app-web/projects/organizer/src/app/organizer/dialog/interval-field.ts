import { ChangeDetectionStrategy, Component, inject, input, model } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { PERIOD_UNITS, PeriodUnit } from '../data/organizer-models';
import { TaskTextService } from '../shared/task-text.service';
import { DraftInterval } from './task-draft.service';

@Component({
  selector: 'app-interval-field',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <input
        class="in num"
        type="number"
        min="1"
        max="999"
        [attr.data-testid]="testId() + '-count'"
        [attr.aria-label]="t('organizer.task.howMany')"
        [value]="value().count"
        (input)="changeCount($event)"
      />
      <select
        class="in"
        [attr.data-testid]="testId() + '-unit'"
        [attr.aria-label]="t('organizer.task.unit')"
        (change)="changeUnit($event)"
      >
        @for (unit of units; track unit) {
          <option [value]="unit" [selected]="unit === value().unit">
            {{ taskTextService.unit({ count: +value().count, unit }) }}
          </option>
        }
      </select>
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class IntervalField {
  protected readonly taskTextService = inject(TaskTextService);
  protected readonly units = PERIOD_UNITS;

  readonly value = model.required<DraftInterval>();
  readonly testId = input.required<string>();

  protected changeCount(event: Event): void {
    const count = (event.target as HTMLInputElement).value;
    this.value.update((interval) => ({ ...interval, count }));
  }

  protected changeUnit(event: Event): void {
    const unit = (event.target as HTMLSelectElement).value as PeriodUnit;
    this.value.update((interval) => ({ ...interval, unit }));
  }
}
