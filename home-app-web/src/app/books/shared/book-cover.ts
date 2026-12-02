import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import {
  COVER_COLOR_HEX,
  CoverColor,
  DEFAULT_COVER_COLORS,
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
      [class.pearl]="mainColor() === 'MULTICOLOR'"
      [class.ribboned]="showRibbon()"
      [style.--c]="mainHex()"
      [attr.data-colors]="shownColors().join(' ')"
    >
      @if (photoUrl(); as url) {
        <img [src]="url" alt="" />
      } @else {
        <span class="ct">{{ title() }}</span>
        <span class="ca">{{ author() }}</span>
      }
      @if (showRibbon()) {
        <span class="ribbon" aria-hidden="true">
          @for (color of ribbonColors(); track color) {
            <i [class.pearl]="color === 'MULTICOLOR'" [style.--c]="hexOf(color)"></i>
          }
        </span>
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
  readonly colors = input<readonly CoverColor[] | undefined>(DEFAULT_COVER_COLORS);
  readonly photoUrl = input<string | null>(null);

  protected readonly shownColors = computed(() => {
    const colors = this.colors() ?? [];
    return colors.length ? colors : DEFAULT_COVER_COLORS;
  });
  protected readonly mainColor = computed(() => this.shownColors()[0]);
  protected readonly mainHex = computed(() => this.hexOf(this.mainColor()));
  protected readonly lightCover = computed(
    () => !this.photoUrl() && LIGHT_COVER_COLORS.includes(this.mainColor()),
  );
  protected readonly ribbonColors = computed(() =>
    this.photoUrl() ? this.shownColors() : this.shownColors().slice(1),
  );
  protected readonly showRibbon = computed(() => this.ribbonColors().length > 0);

  protected hexOf(color: CoverColor): string {
    return COVER_COLOR_HEX[color] ?? COVER_COLOR_HEX.PURPLE;
  }
}
