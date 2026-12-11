import { ChangeDetectionStrategy, Component, computed, input } from '@angular/core';
import { DEFAULT_COVER_COLOR, isLightColor, isMulticolor } from '../data/book-models';
import { titleWithVolume } from './book-labels';

@Component({
  selector: 'app-book-cover',
  template: `
    <div
      class="cover"
      data-testid="book-cover"
      [class.photo]="!!photoUrl()"
      [class.light]="lightCover()"
      [class.pearl]="pearlCover()"
      [style.--c]="shownColor()"
    >
      @if (photoUrl(); as url) {
        <img [src]="url" alt="" />
      } @else {
        <span class="cover-text">
          <span class="ct" data-testid="cover-title">{{ shownTitle() }}</span>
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
  readonly volume = input.required<number | string | undefined>();
  readonly author = input('');
  readonly color = input<string | undefined>(DEFAULT_COVER_COLOR);
  readonly photoUrl = input<string | null>(null);

  protected readonly shownTitle = computed(() => titleWithVolume(this.title(), this.volume()));
  protected readonly shownColor = computed(() => this.color() ?? DEFAULT_COVER_COLOR);
  protected readonly pearlCover = computed(
    () => !this.photoUrl() && isMulticolor(this.shownColor()),
  );
  protected readonly lightCover = computed(
    () => !this.photoUrl() && isLightColor(this.shownColor()),
  );
}
