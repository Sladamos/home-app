import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { DEFAULT_COVER_COLOR } from '../data/book-models';

const HEX_COLOR = /^#[0-9a-f]{6}$/i;

@Component({
  selector: 'app-book-cover',
  template: `
    <div class="cover" [class.photo]="!!photoUrl()" [style.--c]="safeColor()">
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
  readonly color = input<string | undefined>(DEFAULT_COVER_COLOR);
  readonly photoUrl = input<string | null>(null);

  protected readonly safeColor = computed(() => {
    const color = this.color() ?? '';
    return HEX_COLOR.test(color) ? color : DEFAULT_COVER_COLOR;
  });
}
