import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  linkedSignal,
  signal,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../../shared/app-icon';
import { BookApiService } from '../data/book-api.service';
import { BookSummary, STARTING_COVER_COLORS } from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { BookDialogService } from '../dialog/book-dialog.service';
import { NO_SERIES, emptyDraft, splitList } from '../dialog/book-draft';
import { BookCard } from '../shelf/book-card';
import { ShelfService } from '../shelf/shelf.service';
import { BookSeriesService } from './book-series.service';
import { SeriesPart, movedPart, partIndexOf, partsOf, reorderedBooks } from './series-order';

@Component({
  selector: 'app-series-panel',
  imports: [AppIcon, BookCard, TranslocoDirective],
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
            @for (part of parts(); track part.part; let index = $index) {
              <li
                draggable="true"
                tabindex="0"
                data-testid="series-part"
                [class.dragging]="dragged() === index"
                [class.drop-here]="isDropTarget(index)"
                (dragstart)="startDrag(index, $event)"
                (dragend)="endDrag()"
                (dragover)="dragOver(index, $event)"
                (drop)="dropOn(index, $event)"
                (keydown.alt.arrowup)="moveByKey(index, index - 1, $event)"
                (keydown.alt.arrowdown)="moveByKey(index, index + 1, $event)"
              >
                <span class="grip" aria-hidden="true">⋮⋮</span>
                <span class="part-no">{{ t('books.series.partNo', { part: index + 1 }) }}</span>
                <span class="part-titles">{{ titlesOf(part) }}</span>
              </li>
            }
          </ol>
          <p class="hint">{{ t('books.series.dragHint') }}</p>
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
      <div class="grid series-covers" data-testid="series-books">
        @for (placeholder of books().length ? [] : placeholders(); track $index) {
          <div class="skeleton" aria-hidden="true">
            <div class="sk"></div>
            <div class="ln"></div>
            <div class="ln short"></div>
          </div>
        }
        @for (book of books(); track book.id) {
          <div
            class="drag-cover"
            data-testid="series-book"
            [attr.draggable]="partOf(book) >= 0"
            [class.dragging]="dragged() === partOf(book)"
            [class.drop-here]="isDropTarget(partOf(book))"
            (dragstart)="startDrag(partOf(book), $event)"
            (dragend)="endDrag()"
            (dragover)="dragOver(partOf(book), $event)"
            (drop)="dropOn(partOf(book), $event)"
          >
            <app-book-card [book]="book" (opened)="bookDialogService.openBook(book.id ?? '')" />
          </div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SeriesPanel {
  readonly seriesId = input.required<string>();

  protected readonly shelfService = inject(ShelfService);
  protected readonly bookDialogService = inject(BookDialogService);
  private readonly bookApiService = inject(BookApiService);
  private readonly bookSeriesService = inject(BookSeriesService);

  protected readonly books = computed(() =>
    this.shelfService.loadedSeries() === this.seriesId()
      ? this.shelfService.books().filter((book) => book.details?.series?.id === this.seriesId())
      : [],
  );
  protected readonly placeholders = computed(() =>
    Array.from({ length: this.bookSeriesService.byId(this.seriesId())?.books ?? 0 }),
  );
  protected readonly series = computed(() => this.bookSeriesService.byId(this.seriesId()));
  protected readonly name = linkedSignal(() => this.series()?.name ?? '');
  protected readonly genres = linkedSignal(() => (this.series()?.mainGenres ?? []).join(', '));
  protected readonly parts = computed(() => partsOf(this.books()));
  protected readonly dragged = signal<number | null>(null);
  protected readonly dropTarget = signal<number | null>(null);
  protected readonly saving = signal(false);
  protected readonly problem = signal<string | null>(null);
  protected readonly changed = computed(() => {
    const series = this.series();
    const genresChanged =
      JSON.stringify(splitList(this.genres())) !== JSON.stringify(series?.mainGenres ?? []);
    return this.name().trim() !== (series?.name ?? '') || genresChanged;
  });

  protected partOf(book: BookSummary): number {
    return partIndexOf(this.parts(), book);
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
      next: () => this.afterSave(),
      error: (error: unknown) => this.fail(error),
    });
  }

  protected isDropTarget(index: number): boolean {
    const dragged = this.dragged();
    return dragged !== null && dragged !== index && this.dropTarget() === index;
  }

  protected startDrag(index: number, event: DragEvent): void {
    if (index < 0) {
      event.preventDefault();
      return;
    }
    event.dataTransfer?.setData('text/plain', String(index));
    if (event.dataTransfer) {
      event.dataTransfer.effectAllowed = 'move';
    }
    this.dragged.set(index);
  }

  protected dragOver(index: number, event: DragEvent): void {
    if (this.dragged() === null || index < 0) {
      return;
    }
    event.preventDefault();
    this.dropTarget.set(index);
  }

  protected endDrag(): void {
    this.dragged.set(null);
    this.dropTarget.set(null);
  }

  protected dropOn(index: number, event: DragEvent): void {
    event.preventDefault();
    const from = this.dragged();
    this.endDrag();
    if (from !== null && index >= 0 && from !== index) {
      this.move(from, index);
    }
  }

  protected moveByKey(from: number, to: number, event: Event): void {
    event.preventDefault();
    if (to >= 0 && to < this.parts().length) {
      this.move(from, to);
    }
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

  private move(from: number, to: number): void {
    const newOrder = movedPart(this.parts(), from, to);
    const order = newOrder.map((part) => part.books.map((book) => book.id ?? ''));
    this.shelfService.showInOrder(reorderedBooks(this.books(), newOrder));
    this.problem.set(null);
    this.bookApiService.reorderSeries(this.seriesId(), order).subscribe({
      error: (error: unknown) => {
        this.problem.set(messageKeyOf(error));
        this.shelfService.refresh();
      },
    });
  }

  private afterSave(): void {
    this.saving.set(false);
    this.problem.set(null);
    this.shelfService.refresh();
  }

  private fail(error: unknown): void {
    this.saving.set(false);
    this.problem.set(messageKeyOf(error));
  }
}
