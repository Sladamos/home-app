import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { CsHabit } from '../data/games-models';
import { ChartSeries } from '../shared/chart-models';
import { LineChart } from '../shared/line-chart';
import { SportModal } from '../shared/sport-modal';
import { CsHabitFormatService } from './cs-habit-format.service';

const STEPS = ['how1', 'how2', 'how3'] as const;

@Component({
  selector: 'app-cs-habit-dialog',
  imports: [LineChart, SportModal, TranslocoDirective],
  template: `
    <app-sport-modal
      *transloco="let t"
      testId="cs-habit-dialog"
      size="wide"
      [heading]="t('sport.games.cs.habits.' + habit().habit + '.name')"
      (closed)="closed.emit()"
    >
      <p>
        {{ t('sport.games.cs.habits.' + habit().habit + '.what', { value: value(habit().you) }) }}
      </p>
      <div class="habit-dialog">
        <section class="chart-card">
          <h3>{{ t('sport.games.cs.habits.lastMatches') }}</h3>
          <app-line-chart
            [title]="t('sport.games.cs.habits.lastMatches')"
            [series]="series()"
            [yLabel]="valueLabel"
            [xLabel]="matchLabel"
          />
          @if (habit().pro !== null) {
            <p class="hint">
              {{ t('sport.games.cs.habits.pro') }}:
              {{ t('sport.games.cs.habits.proLine', { count: proPlayers() }) }}
            </p>
          }
        </section>
        <section class="chart-card">
          <h3>{{ t('sport.games.cs.habits.howTo') }}</h3>
          <ol data-testid="cs-habit-steps">
            @for (step of steps; track step) {
              <li>{{ t('sport.games.cs.habits.' + habit().habit + '.' + step) }}</li>
            }
          </ol>
        </section>
      </div>
    </app-sport-modal>
  `,
  styles: `
    .habit-dialog {
      display: grid;
      grid-template-columns: repeat(auto-fit, minmax(300px, 1fr));
      gap: 16px;
    }
    ol {
      margin: 0;
      padding-left: 20px;
      line-height: 1.55;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CsHabitDialog {
  private readonly csHabitFormatService = inject(CsHabitFormatService);
  private readonly translocoService = inject(TranslocoService);

  readonly habit = input.required<CsHabit>();
  readonly proPlayers = input.required<number>();
  readonly closed = output<void>();

  protected readonly steps = STEPS;
  protected readonly valueLabel = (value: number): string => this.value(value);
  protected readonly matchLabel = (index: number): string => String(index + 1);

  protected readonly series = computed<readonly ChartSeries[]>(() => {
    const habit = this.habit();
    const last = Math.max(habit.recent.length - 1, 1);
    const flat = (value: number) => [
      { x: 0, y: value, label: this.value(value) },
      { x: last, y: value, label: this.value(value) },
    ];
    const lines: ChartSeries[] = [
      {
        name: this.translocoService.translate('sport.games.cs.habits.you'),
        colour: 'var(--cs)',
        points: habit.recent.map((value, index) => ({
          x: index,
          y: value,
          label: this.value(value),
        })),
        dots: true,
      },
      {
        name: this.translocoService.translate('sport.games.cs.habits.level'),
        colour: 'var(--habit-level)',
        points: flat(habit.level),
        dots: false,
      },
    ];
    if (habit.pro !== null) {
      lines.push({
        name: this.translocoService.translate('sport.games.cs.habits.pro'),
        colour: 'var(--habit-pro)',
        points: flat(habit.pro),
        dots: false,
      });
    }
    return lines;
  });

  protected value(value: number): string {
    return this.csHabitFormatService.valueOf(this.habit().habit, value);
  }
}
