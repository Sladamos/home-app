import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { DateField, LocalFormatService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { OrganizerDialogService } from '../dialog/organizer-dialog.service';
import { OrganizerModal } from '../shared/organizer-modal';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { HistoryActionService } from './history-action.service';
import { HISTORY_PERIODS, HistoryPeriod, HistoryPeriodService } from './history-period.service';

@Component({
  selector: 'app-clear-history-form',
  imports: [DateField, OrganizerModal, TranslocoDirective],
  template: `
    <app-organizer-modal
      *transloco="let t"
      testId="clear-history-form"
      [heading]="t('organizer.history.clear')"
      (closed)="organizerDialogService.close()"
    >
      <div class="periods">
        @for (option of periods; track option) {
          <button
            type="button"
            class="btn"
            [attr.data-testid]="'period-' + option"
            [attr.aria-pressed]="option === period()"
            (click)="choose(option)"
          >
            {{ t('organizer.history.periods.' + option) }}
          </button>
        }
      </div>
      @if (period() !== 'ALL') {
        <div class="line">
          <span>{{ t('organizer.history.doneBefore') }}</span>
          <app-date-field
            testId="done-before"
            [value]="doneBefore()"
            (valueChange)="chooseDay($event)"
          />
        </div>
      }
      <p class="sum" role="status" data-testid="to-clear">
        {{ t(sumKey(), { count: count() }) }}
      </p>
      <div class="d-footer">
        <button
          type="button"
          class="btn"
          data-testid="cancel"
          (click)="organizerDialogService.close()"
        >
          {{ t('app.cancel') }}
        </button>
        <button
          type="button"
          class="btn danger"
          data-testid="clear"
          [disabled]="!count() || organizerSavingService.saving()"
          (click)="historyActionService.clear(doneBefore(), count())"
        >
          {{ t('organizer.remove') }}
        </button>
      </div>
    </app-organizer-modal>
  `,
  styles: `
    .periods {
      display: grid;
      grid-template-columns: 1fr 1fr;
      gap: 8px;
    }
    .periods .btn[aria-pressed='true'] {
      border-color: var(--accent);
      box-shadow: inset 0 0 0 1px var(--accent);
    }
    .sum {
      margin: 0;
      color: var(--muted);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ClearHistoryForm {
  private readonly historyPeriodService = inject(HistoryPeriodService);
  private readonly localFormatService = inject(LocalFormatService);
  protected readonly historyActionService = inject(HistoryActionService);
  protected readonly organizerDialogService = inject(OrganizerDialogService);
  protected readonly organizerSavingService = inject(OrganizerSavingService);

  protected readonly periods = HISTORY_PERIODS;
  protected readonly period = signal<HistoryPeriod | null>('YEAR');
  protected readonly doneBefore = signal(this.historyPeriodService.startOf('YEAR'));
  protected readonly count = computed(() =>
    this.historyPeriodService.countBefore(this.doneBefore()),
  );
  protected readonly sumKey = computed(() =>
    this.count()
      ? this.localFormatService.pluralKey('organizer.history.toClear', this.count())
      : 'organizer.history.nothingToClear',
  );

  protected choose(period: HistoryPeriod): void {
    this.period.set(period);
    this.doneBefore.set(this.historyPeriodService.startOf(period));
  }

  protected chooseDay(day: string): void {
    this.period.set(null);
    this.doneBefore.set(day);
  }
}
