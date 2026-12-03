import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { DEFAULT_COVER_COLOR, isLightColor } from '../data/book-models';

@Component({
  selector: 'app-book-cover',
  template: `
    <div
      class="cover"
      data-testid="book-cover"
      [class.photo]="!!photoUrl()"
      [class.light]="lightCover()"
      [style.--c]="shownColor()"
    >
      @if (photoUrl(); as url) {
        <img [src]="url" alt="" />
      } @else {
        <span class="cover-text">
          <span class="ct">{{ title() }}</span>
          <span class="ca">{{ author() }}</span>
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
  readonly color = input<string | undefined>(DEFAULT_COVER_COLOR);
  readonly photoUrl = input<string | null>(null);

  protected readonly shownColor = computed(() => this.color() ?? DEFAULT_COVER_COLOR);
  protected readonly lightCover = computed(
    () => !this.photoUrl() && isLightColor(this.shownColor()),
  );
}
