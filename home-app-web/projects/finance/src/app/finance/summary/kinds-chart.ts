import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  output,
  signal,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { FinanceDialogService } from '../dialog/finance-dialog.service';
import { LimitService } from '../limits/limit.service';
import { FinanceIcon } from '../shared/finance-icon';
import { MoneyService } from '../shared/money.service';
import { ChartService } from './chart.service';
import { SummaryService } from './summary.service';

const GAP = 0.6;
const THINNEST = 0.3;

@Component({
  selector: 'app-kinds-chart',
  imports: [FinanceIcon, TranslocoDirective],
  template: `
    <section class="chart-card" data-testid="kinds-breakdown" *transloco="let t">
      <div class="card-head">
        <h2>{{ t('finance.heroKinds.title') }}</h2>
        @if (!limitService.uses().length) {
          <button
            type="button"
            class="btn"
            data-testid="edit-limits"
            (click)="financeDialogService.setLimits()"
          >
            {{ t('finance.limit.set') }}
          </button>
        }
      </div>
      <div class="donut-chart">
        <div class="donut" (pointerleave)="pointed.set(null)">
          <svg viewBox="0 0 42 42" aria-hidden="true">
            @for (slice of arcs(); track slice.key) {
              <circle
                cx="21"
                cy="21"
                r="17"
                pathLength="100"
                [class.dimmed]="pointed() && pointed() !== slice.key"
                [style.stroke]="slice.color"
                [attr.stroke-dasharray]="slice.length + ' ' + (100 - slice.length)"
                [attr.stroke-dashoffset]="-slice.start"
                (pointerenter)="pointed.set(slice.key)"
              />
            }
          </svg>
          <span>
            <b>{{ moneyService.text(shown().amount) }}</b>
            <small>{{ percent(shown().share) }}</small>
          </span>
        </div>
        <div class="chart-rows">
          @for (row of chartService.kindRows(); track row.kind.id) {
            <button
              type="button"
              class="chart-row"
              data-testid="spent-kind"
              [class.dimmed]="pointed() && pointed() !== row.sliceKey"
              (pointerenter)="pointed.set(row.sliceKey)"
              (pointerleave)="pointed.set(null)"
              (focus)="pointed.set(row.sliceKey)"
              (blur)="pointed.set(null)"
              (click)="chosen.emit(row.kind.id)"
            >
              <i class="dot" [style.background]="row.color"></i>
              <app-finance-icon [name]="row.kind.icon" />
              <span class="name">{{ row.kind.name }}</span>
              <small>{{ percent(row.share) }}</small>
              <b class="money">{{ moneyService.text(row.amount) }}</b>
            </button>
          }
        </div>
      </div>
    </section>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class KindsChart {
  private readonly summaryService = inject(SummaryService);
  protected readonly limitService = inject(LimitService);
  protected readonly financeDialogService = inject(FinanceDialogService);
  protected readonly chartService = inject(ChartService);
  protected readonly moneyService = inject(MoneyService);

  readonly chosen = output<string>();

  protected readonly pointed = signal<string | null>(null);
  protected readonly arcs = computed(() => {
    const slices = this.chartService.kindSlices();
    const gap = slices.length > 1 ? GAP : 0;
    return slices.map((slice) => ({ ...slice, length: Math.max(THINNEST, slice.share - gap) }));
  });
  protected readonly shown = computed(() => {
    const slice = this.chartService.kindSlices().find(({ key }) => key === this.pointed());
    return slice ?? { amount: this.summaryService.sums().spent, share: 100 };
  });

  protected percent(share: number): string {
    return share < 1 ? '<1%' : `${Math.round(share)}%`;
  }
}
