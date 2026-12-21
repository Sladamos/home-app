import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Flat, STARS } from '../data/flat-models';
import { FlatService } from '../data/flat.service';

@Component({
  selector: 'app-flat-stars',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @let shared = flatService.shared();
      <div
        class="stars"
        role="group"
        data-testid="my-stars"
        [attr.aria-label]="t('flat.stars.mine')"
      >
        <span class="who">{{ t(shared ? 'flat.stars.me' : 'flat.stars.mine') }}</span>
        @for (star of stars; track star) {
          <button
            type="button"
            [class.on]="star <= flat().ratings.mine"
            [attr.data-testid]="'star-' + star"
            [attr.aria-label]="t('flat.outOfFive', { value: star })"
            [attr.aria-pressed]="star === flat().ratings.mine"
            (click)="rate(star)"
          >
            ★
          </button>
        }
      </div>
      @if (shared) {
        <div
          class="stars"
          role="img"
          data-testid="partner-stars"
          [attr.aria-label]="partnerLabel(t('flat.stars.partner'))"
        >
          <span class="who">{{
            flatService.sharing().partnerName ?? t('flat.stars.partner')
          }}</span>
          @for (star of stars; track star) {
            <span [class.on]="star <= flat().ratings.partner">★</span>
          }
        </div>
      }
    </ng-container>
  `,
  styles: `
    :host {
      display: grid;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class FlatStars {
  protected readonly flatService = inject(FlatService);

  readonly flat = input.required<Flat>();

  protected readonly stars = STARS;

  protected partnerLabel(unnamed: string): string {
    const name = this.flatService.sharing().partnerName ?? unnamed;
    return `${name}: ${this.flat().ratings.partner} / ${STARS.length}`;
  }

  protected rate(star: number): void {
    const { id, ratings } = this.flat();
    this.flatService.rate(id, ratings.mine === star ? 0 : star);
  }
}
