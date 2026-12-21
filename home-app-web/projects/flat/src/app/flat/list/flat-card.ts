import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { Flat } from '../data/flat-models';
import { FlatScoreService } from '../score/flat-score.service';
import { FlatTextService } from '../score/flat-text.service';
import { ScoreRing } from '../score/score-ring';
import { FlatPhoto } from '../shared/flat-photo';

@Component({
  selector: 'app-flat-card',
  imports: [FlatPhoto, RouterLink, ScoreRing, TranslocoDirective],
  template: `
    <article
      *transloco="let t"
      class="flat-card"
      data-testid="flat-card"
      [class.off]="flat().status === 'REJECTED'"
    >
      <div class="shot">
        <app-flat-photo [flat]="flat()" />
        <app-score-ring [flat]="flat()" />
        <span class="tag" [class]="flat().status">{{ t('flat.status.' + flat().status) }}</span>
      </div>
      <div class="about">
        <div class="name">
          <h3>
            <a data-testid="open-flat" [routerLink]="['/flats', flat().id]">{{ flat().name }}</a>
          </h3>
          <b>{{ flatTextService.monthlyCost(flat()) }}</b>
        </div>
        <p class="muted">{{ flatTextService.about(flat()) }}</p>
        <div class="marks">
          @if (broken().length) {
            <span class="mark bad">{{
              t('flat.score.broken', { criteria: flatTextService.names(broken()) })
            }}</span>
          }
          @if (problems(); as count) {
            <span class="mark bad">{{ t('flat.visit.problemCount', { count }) }}</span>
          }
          @if (flat().status === 'VISIT' && flat().visitAt; as visitAt) {
            <span class="mark info">{{ flatTextService.visit(visitAt) }}</span>
          }
          @for (amenity of flat().amenities; track amenity) {
            <span class="mark">{{ t('flat.amenity.' + amenity) }}</span>
          }
        </div>
      </div>
    </article>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlatCard {
  private readonly flatScoreService = inject(FlatScoreService);
  protected readonly flatTextService = inject(FlatTextService);

  readonly flat = input.required<Flat>();

  protected readonly broken = computed(() => this.flatScoreService.brokenOf(this.flat()));
  protected readonly problems = computed(
    () => Object.values(this.flat().checks).filter((answer) => answer === 'BAD').length,
  );
}
