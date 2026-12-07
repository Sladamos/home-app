import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

const MAX_RATING = 5;

@Component({
  selector: 'app-book-stars',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <span
        class="stars"
        [class.fav]="favorite()"
        role="img"
        [attr.aria-label]="
          rating() ? t('books.rating.of', { rating: rating() }) : t('books.rating.none')
        "
      >
        @for (star of stars(); track $index) {
          @if (star) {
            <span>★</span>
          } @else {
            <span class="off">☆</span>
          }
        }
      </span>
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BookStars {
  readonly rating = input<number | undefined>(undefined);
  readonly favorite = input(false);

  protected readonly stars = computed(() =>
    Array.from({ length: MAX_RATING }, (_, index) => index < (this.rating() ?? 0)),
  );
}
