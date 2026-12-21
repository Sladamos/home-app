import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { Flat, VISIT_QUESTIONS } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { FlatPhoto } from '../shared/flat-photo';
import { CRITERIA, FlatScoreService } from '../score/flat-score.service';
import { FlatTextService } from '../score/flat-text.service';
import { ScoreRing } from '../score/score-ring';
import { ComparisonService } from './comparison.service';

interface ComparedCell {
  readonly flat: Flat;
  readonly text: string;
  readonly best: boolean;
  readonly broken: boolean;
}

@Component({
  selector: 'app-compare-page',
  imports: [FlatPhoto, RouterLink, ScoreRing, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('flat.side.compare') }}</h2>
      </div>
      <div class="picks">
        @for (flat of flatService.flats(); track flat.id) {
          <button
            type="button"
            data-testid="compare-pick"
            [attr.aria-pressed]="comparisonService.has(flat.id)"
            (click)="comparisonService.toggle(flat.id)"
          >
            {{ flat.name }}
          </button>
        }
      </div>
      @if (compared().length) {
        <div
          class="table-wrap"
          tabindex="0"
          role="region"
          [attr.aria-label]="t('flat.side.compare')"
        >
          <table class="compared" data-testid="comparison">
            <thead>
              <tr>
                <td></td>
                @for (flat of compared(); track flat.id) {
                  <th scope="col">
                    <a [routerLink]="['/flats', flat.id]">
                      <app-flat-photo [flat]="flat" />
                      <span>{{ flat.name }}</span>
                    </a>
                  </th>
                }
              </tr>
            </thead>
            <tbody>
              <tr>
                <th scope="row">{{ t('flat.score.title') }}</th>
                @for (flat of compared(); track flat.id) {
                  <td><app-score-ring [flat]="flat" /></td>
                }
              </tr>
              @for (row of rows(); track row.key) {
                <tr>
                  <th scope="row">{{ t(row.key) }}</th>
                  @for (cell of row.cells; track cell.flat.id) {
                    <td [class.best]="cell.best" [class.bad]="cell.broken">{{ cell.text }}</td>
                  }
                </tr>
              }
            </tbody>
          </table>
        </div>
      } @else {
        <div class="empty">
          {{ t(flatService.flats().length ? 'flat.compare.none' : 'flat.list.empty') }}
        </div>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ComparePage {
  protected readonly flatService = inject(FlatService);
  protected readonly comparisonService = inject(ComparisonService);
  private readonly flatScoreService = inject(FlatScoreService);
  private readonly flatTextService = inject(FlatTextService);
  private readonly translocoService = inject(TranslocoService);

  protected readonly compared = this.comparisonService.flats;
  protected readonly rows = computed(() => {
    const criteria = CRITERIA.map((criterion) => ({
      key: `flat.criterion.${criterion}`,
      cells: this.cells({
        text: (flat) => this.flatTextService.value(flat, criterion),
        value: (flat) => this.flatScoreService.valueOf(flat, criterion),
        broken: (flat) => this.flatScoreService.brokenOf(flat).includes(criterion),
      }),
    }));
    const start = {
      key: 'flat.costs.start',
      cells: this.cells({
        text: (flat) => this.flatTextService.money(this.flatScoreService.startCost(flat)),
        value: (flat) => -this.flatScoreService.startCost(flat),
      }),
    };
    const stars = {
      key: this.flatService.shared() ? 'flat.stars.ours' : 'flat.stars.mine',
      cells: this.cells({
        text: ({ ratings }) =>
          this.flatService.shared()
            ? `${ratings.mine || '–'} / ${ratings.partner || '–'}`
            : `${ratings.mine || '–'}`,
        value: ({ ratings }) => ratings.mine + ratings.partner,
      }),
    };
    const problems = {
      key: 'flat.visit.problems',
      cells: this.cells({ text: (flat) => this.problemsOf(flat), value: () => 0 }),
    };
    return [...criteria, start, stars, problems];
  });

  private cells({
    text,
    value,
    broken = () => false,
  }: {
    readonly text: (flat: Flat) => string;
    readonly value: (flat: Flat) => number | null;
    readonly broken?: (flat: Flat) => boolean;
  }): readonly ComparedCell[] {
    const flats = this.compared();
    const values = flats.map(value);
    const known = values.filter((one) => one !== null);
    const highest = Math.max(...known);
    const different = known.some((one) => one !== highest);
    return flats.map((flat, position) => ({
      flat,
      text: text(flat),
      best: different && values[position] === highest,
      broken: broken(flat),
    }));
  }

  private problemsOf({ checks }: Flat): string {
    const bad = VISIT_QUESTIONS.filter((question) => checks[question] === 'BAD');
    if (bad.length > 0) {
      const names = bad.map((question) =>
        this.translocoService.translate(`flat.visit.questions.${question}`),
      );
      return names.join(', ');
    }
    const checked = Object.keys(checks).length > 0;
    return this.translocoService.translate(checked ? 'flat.visit.fine' : 'flat.visit.unchecked');
  }
}
