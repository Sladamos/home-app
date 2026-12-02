import {
  ChangeDetectionStrategy,
  Component,
  computed,
  effect,
  inject,
  input,
  linkedSignal,
  signal,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../../shared/app-icon';
import { BookApiService } from '../data/book-api.service';
import { BookShelfPage, BookSummary, STARTING_COVER_COLORS } from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { BookDialogService } from '../dialog/book-dialog.service';
import { NO_SERIES, emptyDraft, splitList } from '../dialog/book-draft';
import { ShelfService } from '../shelf/shelf.service';
import { BookSeriesService } from './book-series.service';

export interface SeriesPart {
  readonly part: number;
  readonly books: readonly BookSummary[];
}

export function partsOf(books: readonly BookSummary[]): SeriesPart[] {
  const byPart = new Map<number, BookSummary[]>();
  for (const book of books) {
    const series = book.details?.series;
    if (series?.slot === 'PART' && series.part) {
      byPart.set(series.part, [...(byPart.get(series.part) ?? []), book]);
    }
  }
  return [...byPart.entries()]
    .sort(([first], [second]) => first - second)
    .map(([part, partBooks]) => ({ part, books: partBooks }));
}

export function movedPart(parts: readonly SeriesPart[], from: number, to: number): SeriesPart[] {
  const moved = [...parts];
  const [part] = moved.splice(from, 1);
  moved.splice(to, 0, part);
  return moved;
}

@Component({
  selector: 'app-series-panel',
  imports: [AppIcon, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <section class="series-panel" data-testid="series-panel">
        <div class="series-edit">
          <div class="f">
            <label for="series-name">{{ t('books.series.name') }}</label>
            <input
              id="series-name"
              data-testid="series-name"
              [value]="name()"
              (input)="name.set(valueOf($event))"
            />
          </div>
          <div class="f">
            <label for="series-genres">{{ t('books.series.mainGenres') }}</label>
            <input
              id="series-genres"
              data-testid="series-genres"
              [value]="genres()"
              (input)="genres.set(valueOf($event))"
            />
          </div>
          <button
            type="button"
            class="btn primary"
            data-testid="series-save"
            [disabled]="!changed() || saving()"
            (click)="save()"
          >
            {{ t('books.series.save') }}
          </button>
        </div>
        <p class="hint">{{ t('books.series.genresHint') }}</p>
        @if (problem(); as error) {
          <p class="note save-err" role="alert">{{ t(error) }}</p>
        }
        @if (parts().length) {
          <h3>{{ t('books.series.order') }}</h3>
          <ol class="series-parts" data-testid="series-parts">
            @for (part of parts(); track part.part; let index = $index; let lastPart = $last) {
              <li
                draggable="true"
                data-testid="series-part"
                [class.dragging]="dragged() === index"
                (dragstart)="dragged.set(index)"
                (dragend)="dragged.set(null)"
                (dragover)="$event.preventDefault()"
                (drop)="dropOn(index, $event)"
              >
                <span class="grip" aria-hidden="true">⋮⋮</span>
                <span class="part-no">{{ t('books.series.partNo', { part: index + 1 }) }}</span>
                <span class="part-titles">{{ titlesOf(part) }}</span>
                <button
                  type="button"
                  class="icon-btn"
                  data-testid="part-up"
                  [disabled]="index === 0 || saving()"
                  [attr.aria-label]="t('books.series.moveUp')"
                  [attr.title]="t('books.series.moveUp')"
                  (click)="move(index, index - 1)"
                >
                  <app-icon name="up" />
                </button>
                <button
                  type="button"
                  class="icon-btn down"
                  data-testid="part-down"
                  [disabled]="lastPart || saving()"
                  [attr.aria-label]="t('books.series.moveDown')"
                  [attr.title]="t('books.series.moveDown')"
                  (click)="move(index, index + 1)"
                >
                  <app-icon name="up" />
                </button>
              </li>
            }
          </ol>
        }
        <div class="series-panel-actions">
          <button type="button" class="btn" data-testid="series-add-part" (click)="addPart()">
            <app-icon name="plus" />{{ t('books.series.nextPart') }}
          </button>
          <button
            type="button"
            class="btn text"
            data-testid="series-close"
            (click)="shelfService.changeFilters({ series: null })"
          >
            {{ t('books.series.close') }}
          </button>
        </div>
      </section>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SeriesPanel {
  readonly seriesId = input.required<string>();

  protected readonly shelfService = inject(ShelfService);
  private readonly bookApiService = inject(BookApiService);
  private readonly bookSeriesService = inject(BookSeriesService);
  private readonly bookDialogService = inject(BookDialogService);

  private readonly books = signal<BookSummary[]>([]);
  protected readonly series = computed(() => this.bookSeriesService.byId(this.seriesId()));
  protected readonly name = linkedSignal(() => this.series()?.name ?? '');
  protected readonly genres = linkedSignal(() => (this.series()?.mainGenres ?? []).join(', '));
  protected readonly parts = computed(() => partsOf(this.books()));
  protected readonly dragged = signal<number | null>(null);
  protected readonly saving = signal(false);
  protected readonly problem = signal<string | null>(null);
  protected readonly changed = computed(() => {
    const series = this.series();
    const genresChanged =
      JSON.stringify(splitList(this.genres())) !== JSON.stringify(series?.mainGenres ?? []);
    return this.name().trim() !== (series?.name ?? '') || genresChanged;
  });

  constructor() {
    effect(() => {
      this.shelfService.books();
      this.load(this.seriesId());
    });
  }

  protected valueOf(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  protected titlesOf(part: SeriesPart): string {
    return part.books.map((book) => book.title ?? '').join(' · ');
  }

  protected save(): void {
    const series = this.series();
    const mainGenres = splitList(this.genres());
    const genresChanged = JSON.stringify(mainGenres) !== JSON.stringify(series?.mainGenres ?? []);
    const change = {
      name: this.name().trim() !== series?.name ? this.name().trim() : undefined,
      mainGenres: genresChanged ? mainGenres : undefined,
    };
    this.saving.set(true);
    this.bookApiService.patchSeries(this.seriesId(), change).subscribe({
      next: () => this.afterChange(),
      error: (error: unknown) => this.fail(error),
    });
  }

  protected dropOn(index: number, event: DragEvent): void {
    event.preventDefault();
    const from = this.dragged();
    this.dragged.set(null);
    if (from !== null && from !== index) {
      this.move(from, index);
    }
  }

  protected move(from: number, to: number): void {
    const order = movedPart(this.parts(), from, to).map((part) =>
      part.books.map((book) => book.id ?? ''),
    );
    this.saving.set(true);
    this.bookApiService.reorderSeries(this.seriesId(), order).subscribe({
      next: () => this.afterChange(),
      error: (error: unknown) => this.fail(error),
    });
  }

  protected addPart(): void {
    const series = this.series();
    const lastPart = this.parts().at(-1)?.part ?? 0;
    const color = STARTING_COVER_COLORS[Math.floor(Math.random() * STARTING_COVER_COLORS.length)];
    const authors = this.books()[0]?.authors;
    this.bookDialogService.openNewBook({
      ...emptyDraft(color),
      authorship: authors?.authorship ?? 'NAMED',
      authors: (authors?.names ?? []).join(', '),
      genres: (series?.mainGenres ?? []).join(', '),
      series: {
        ...NO_SERIES,
        id: this.seriesId(),
        name: series?.name ?? '',
        part: String(lastPart + 1),
      },
    });
  }

  private load(seriesId: string): void {
    this.bookApiService.seriesBooks(seriesId).subscribe({
      next: (page) => this.books.set(booksOf(page)),
      error: (error: unknown) => this.problem.set(messageKeyOf(error)),
    });
  }

  private afterChange(): void {
    this.saving.set(false);
    this.problem.set(null);
    this.shelfService.refresh();
  }

  private fail(error: unknown): void {
    this.saving.set(false);
    this.problem.set(messageKeyOf(error));
  }
}

function booksOf(page: BookShelfPage): BookSummary[] {
  return (page.entries ?? []).flatMap((entry) => (entry.book ? [entry.book] : []));
}
