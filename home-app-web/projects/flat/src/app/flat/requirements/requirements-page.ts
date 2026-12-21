import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { Requirement } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { FlatScoreService } from '../score/flat-score.service';
import { FlatTextService } from '../score/flat-text.service';
import { ScoreRing } from '../score/score-ring';
import { DotsField } from '../shared/dots-field';
import { FlatPhoto } from '../shared/flat-photo';

const HIGHEST_LIMIT = 1_000_000;

@Component({
  selector: 'app-requirements-page',
  imports: [DotsField, FlatPhoto, RouterLink, ScoreRing, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('flat.side.requirements') }}</h2>
      </div>
      <div class="needs">
        <div class="box">
          @for (requirement of flatService.requirements(); track requirement.criterion) {
            @let name = t('flat.criterion.' + requirement.criterion);
            <div class="need" [attr.data-testid]="'need-' + requirement.criterion">
              <b>{{ name }}</b>
              @if (requirement.limit !== undefined) {
                <label class="limit">
                  <input
                    #limit
                    type="number"
                    min="1"
                    data-testid="limit"
                    [value]="requirement.limit"
                    [attr.aria-label]="t('flat.requirement.limit', { name })"
                    (change)="changeLimit(requirement, limit)"
                  />
                  {{ t('flat.limit.' + requirement.criterion) }}
                </label>
              } @else {
                <span></span>
              }
              <app-dots-field
                [label]="t('flat.requirement.weight', { name })"
                [value]="requirement.weight"
                (picked)="weigh(requirement, $event)"
              />
              <button
                type="button"
                class="must"
                data-testid="required"
                [attr.aria-label]="t('flat.requirement.requiredNamed', { name })"
                [attr.aria-pressed]="requirement.required"
                (click)="change(requirement, { required: !requirement.required })"
              >
                {{ t('flat.requirement.required') }}
              </button>
            </div>
          }
        </div>
        <div class="box rank" data-testid="ranking">
          <h3>{{ t('flat.requirement.ranking') }}</h3>
          @for (flat of ranking(); track flat.id; let position = $index) {
            @let broken = flatScoreService.brokenOf(flat);
            <a [routerLink]="['/flats', flat.id]">
              <em>{{ position + 1 }}</em>
              <app-flat-photo [flat]="flat" />
              <span>
                <b>{{ flat.name }}</b>
                @if (broken.length) {
                  <small class="bad">{{
                    t('flat.score.broken', { criteria: flatTextService.names(broken) })
                  }}</small>
                } @else {
                  <small>{{ flatTextService.monthlyCost(flat) }}</small>
                }
              </span>
              <app-score-ring [flat]="flat" />
            </a>
          } @empty {
            <p class="muted">{{ t('flat.list.empty') }}</p>
          }
        </div>
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RequirementsPage {
  protected readonly flatService = inject(FlatService);
  protected readonly flatScoreService = inject(FlatScoreService);
  protected readonly flatTextService = inject(FlatTextService);

  protected readonly ranking = computed(() => {
    const wanted = this.flatService.flats().filter(({ status }) => status !== 'REJECTED');
    return this.flatScoreService.ranked(wanted);
  });

  protected weigh(requirement: Requirement, weight: number): void {
    this.change(requirement, { weight: requirement.weight === weight ? weight - 1 : weight });
  }

  protected changeLimit(requirement: Requirement, input: HTMLInputElement): void {
    const limit = Math.round(input.valueAsNumber);
    if (limit > 0 && limit <= HIGHEST_LIMIT) {
      this.change(requirement, { limit });
    } else {
      input.value = String(requirement.limit);
    }
  }

  protected change(requirement: Requirement, change: Partial<Requirement>): void {
    this.flatService.changeRequirement({ ...requirement, ...change });
  }
}
