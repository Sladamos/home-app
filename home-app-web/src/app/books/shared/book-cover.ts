import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import {
  COVER_COLOR_HEX,
  CoverColor,
  DEFAULT_COVER_COLOR,
  LIGHT_COVER_COLORS,
} from '../data/book-models';

@Component({
  selector: 'app-book-cover',
  template: `
    <div
      class="cover"
      data-testid="book-cover"
      [class.photo]="!!photoUrl()"
      [class.light]="lightCover()"
      [class.pearl]="shownColor() === 'MULTICOLOR'"
      [style.--c]="hex()"
      [attr.data-color]="shownColor()"
    >
      @if (photoUrl(); as url) {
        <img [src]="url" alt="" />
      } @else {
        <span class="ct">{{ title() }}</span>
        <span class="ca">{{ author() }}</span>
      }
    </div>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BookCover {
  readonly title = input('');
  readonly author = input('');
  readonly color = input<CoverColor | undefined>(DEFAULT_COVER_COLOR);
  readonly photoUrl = input<string | null>(null);

  protected readonly shownColor = computed(() => this.color() ?? DEFAULT_COVER_COLOR);
  protected readonly hex = computed(() => COVER_COLOR_HEX[this.shownColor()]);
  protected readonly lightCover = computed(
    () => !this.photoUrl() && LIGHT_COVER_COLORS.includes(this.shownColor()),
  );
}
