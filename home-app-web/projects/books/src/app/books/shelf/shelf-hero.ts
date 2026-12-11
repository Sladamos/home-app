import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { BookApiService } from '../data/book-api.service';
import { BookSummary, ReadingShelf } from '../data/book-models';
import { BookCover } from '../shared/book-cover';
import { authorsText, firstAuthorText, titleWithVolume } from '../shared/book-labels';
import { ShelfService } from './shelf.service';
import { ClockService, LocalFormatService } from '@home-app/shell';

const MORNING_STARTS = 5;
const DAY_ENDS = 18;
const READING_TILES: readonly ReadingShelf[] = ['FINISHED', 'NOT_FINISHED'];

type HeroTileId = 'ALL' | ReadingShelf;

interface HeroTile {
  readonly id: HeroTileId;
  readonly books: number;
  readonly chosen: boolean;
}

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
            @for (tile of tiles(); track tile.id) {
              <button
                type="button"
                class="hero-stat"
                [attr.data-testid]="'hero-' + tile.id"
                [attr.aria-pressed]="tile.chosen"
                (click)="show(tile.id)"
              >
                <strong>{{ tile.books }}</strong>
                <span>{{
                  t(localFormatService.pluralKey('books.hero.stat.' + tile.id, tile.books))
                }}</span>
              </button>
            }
          </div>
        </div>
        <div class="hero-covers" aria-hidden="true">
          @for (book of covers(); track book.id) {
            <app-book-cover
              [title]="book.title ?? ''"
              [volume]="book.details?.edition?.volumeNumber"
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
  protected readonly authorsText = authorsText;
  protected readonly firstAuthorText = firstAuthorText;

  protected readonly shelfService = inject(ShelfService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly bookApiService = inject(BookApiService);
  private readonly clockService = inject(ClockService);

  protected readonly tiles = computed<readonly HeroTile[]>(() => [
    {
      id: 'ALL',
      books: this.shelfService.allBooks(),
      chosen: this.shelfService.shelf() === 'ALL' && !this.shelfService.filters().reading,
    },
    ...READING_TILES.map((reading) => ({
      id: reading,
      books: this.shelfService.readingCountOf(reading),
      chosen: this.shelfService.readingChosen(reading),
    })),
  ]);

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

  protected show(tile: HeroTileId): void {
    if (tile === 'ALL') {
      void this.shelfService.showAllBooks();
    } else {
      void this.shelfService.chooseReading(tile);
    }
  }

  protected readonly covers = computed<BookSummary[]>(() => {
    const reading = this.shelfService.currentlyReading();
    const shown = this.shelfService.books();
    const unique = [...reading, ...shown].filter(
      (book, index, all) => all.findIndex((other) => other.id === book.id) === index,
    );
    return unique.slice(0, 3);
  });
}
