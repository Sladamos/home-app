import { ChangeDetectionStrategy, Component, computed, inject, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ClockService } from '../../core/clock.service';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { BookApiService } from '../data/book-api.service';
import { BookShelf, BookSummary, COPY_SHELVES } from '../data/book-models';
import { BookCover } from '../shared/book-cover';
import { authorsText, firstAuthorText, titleWithVolume } from '../shared/book-labels';
import { ShelfService } from './shelf.service';

const MORNING_STARTS = 5;
const DAY_ENDS = 18;

@Component({
  selector: 'app-shelf-hero',
  imports: [BookCover, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <section class="hero" data-testid="hero">
        <div>
          <h2>{{ t('books.hero.greeting.' + greeting()) }}</h2>
          <p>
            @if (readingTitles(); as titles) {
              {{ t('books.hero.reading', { titles }) }}
            } @else {
              {{ t('books.hero.notReading') }}
            }
          </p>
          <div class="hero-stats">
            @for (shelf of shelves; track shelf) {
              <button
                type="button"
                class="hero-stat"
                [attr.data-testid]="'hero-shelf-' + shelf"
                [attr.aria-pressed]="shelfService.shelf() === shelf"
                (click)="chosen.emit(shelf)"
              >
                <strong>{{ shelfService.countOf(shelf) }}</strong>
                <span>{{
                  t(
                    localFormatService.pluralKey(
                      'books.hero.stat.' + shelf,
                      shelfService.countOf(shelf)
                    )
                  )
                }}</span>
              </button>
            }
          </div>
        </div>
        <div class="hero-covers" aria-hidden="true">
          @for (book of covers(); track book.id) {
            <app-book-cover
              [title]="titleWithVolume(book.title, book.details?.edition?.volumeNumber)"
              [author]="firstAuthorText(book.authors, t)"
              [color]="book.details?.coverColor"
              [photoUrl]="book.coverId ? bookApiService.coverThumbnailUrl(book.coverId) : null"
            />
          }
        </div>
      </section>
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ShelfHero {
  protected readonly titleWithVolume = titleWithVolume;
  protected readonly authorsText = authorsText;
  protected readonly firstAuthorText = firstAuthorText;

  protected readonly shelfService = inject(ShelfService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly bookApiService = inject(BookApiService);
  private readonly clockService = inject(ClockService);

  readonly chosen = output<BookShelf>();

  protected readonly shelves = COPY_SHELVES;

  protected readonly greeting = computed(() => {
    const hour = this.clockService.now().getHours();
    return hour >= MORNING_STARTS && hour < DAY_ENDS ? 'day' : 'evening';
  });

  protected readonly readingTitles = computed(() =>
    this.shelfService
      .currentlyReading()
      .map((book) => titleWithVolume(book.title, book.details?.edition?.volumeNumber))
      .join(', '),
  );

  protected readonly covers = computed<BookSummary[]>(() => {
    const reading = this.shelfService.currentlyReading();
    const shown = this.shelfService.books();
    const unique = [...reading, ...shown].filter(
      (book, index, all) => all.findIndex((other) => other.id === book.id) === index,
    );
    return unique.slice(0, 3);
  });
}
