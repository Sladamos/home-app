import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Flat } from '../data/flat-models';
import { FlatScoreService } from './flat-score.service';

@Component({
  selector: 'app-score-ring',
  imports: [TranslocoDirective],
  template: `
    <span
      *transloco="let t"
      class="ring"
      role="img"
      data-testid="score"
      [class.bad]="broken()"
      [class.large]="large()"
      [style.--score]="score()"
      [attr.aria-label]="t('flat.score.points', { score: score() })"
      ><b>{{ score() }}</b></span
    >
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ScoreRing {
  private readonly flatScoreService = inject(FlatScoreService);

  readonly flat = input.required<Flat>();
  readonly large = input(false);

  protected readonly score = computed(() => this.flatScoreService.scoreOf(this.flat()));
  protected readonly broken = computed(
    () => this.flatScoreService.brokenOf(this.flat()).length > 0,
  );
}
