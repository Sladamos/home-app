import { ChangeDetectionStrategy, Component, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';

const SPINE_COLORS = [
  '#6d28d9',
  '#b4532a',
  '#1f5f4a',
  '#8b1e2d',
  '#1d5e78',
  '#b8891a',
  '#7e2a5a',
  '#253a7a',
];

export const BOOK_SPINES = SPINE_COLORS.map((color, index) => ({
  color,
  height: `${58 + ((index * 23) % 38)}px`,
}));

@Component({
  selector: 'app-book-loader',
  imports: [TranslocoDirective],
  template: `
    <div class="book-loader" role="status" [class.compact]="compact()" *transloco="let t">
      <div class="spines" aria-hidden="true">
        @for (spine of spines; track $index) {
          <span [style.--c]="spine.color" [style.--i]="$index" [style.--h]="spine.height"></span>
        }
      </div>
      <span class="sr-only">{{ t('books.loadingPage') }}</span>
    </div>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BookLoader {
  readonly compact = input(false);

  protected readonly spines = BOOK_SPINES;
}
