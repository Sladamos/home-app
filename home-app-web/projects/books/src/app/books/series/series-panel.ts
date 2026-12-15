import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  effect,
  inject,
  input,
  linkedSignal,
  signal,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { BookApiService } from '../data/book-api.service';
import { BookSummary, STARTING_COVER_COLORS } from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { BookDialogService } from '../dialog/book-dialog.service';
import { splitList } from '../dialog/book-draft';
import { BookCard } from '../shelf/book-card';
import { GenreField } from '../genres/genre-field';
import { ShelfService } from '../shelf/shelf.service';
import { BookSeriesService } from './book-series.service';
import { BookWalkService } from '../walk/book-walk.service';
import {
  movedBook,
  movedPart,
  partsOf,
  placeOf,
  reorderedBooks,
  reorderedUnnumbered,
  samePlaceGroup,
  unnumberedOf,
} from './series-order';
import { nextPartDraft } from './next-part-draft';
import { AppIcon } from '@home-app/shell';

@Component({
  selector: 'app-series-panel',
  imports: [AppIcon, BookCard, GenreField, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <section class="series-panel" data-testid="series-panel">
        <div class="series-edit">
          <button
            type="button"
            class="btn series-back"
            data-testid="series-close"
            (click)="shelfService.changeFilters({ series: null })"
          >
            <app-icon name="back" />{{ t('books.series.close') }}
          </button>
          <div class="f series-name-field">
            <label for="series-name">{{ t('books.series.name') }}</label>
            <input
              id="series-name"
              data-testid="series-name"
              [value]="name()"
              (input)="name.set(valueOf($event))"
            />
          </div>
          <app-genre-field
            class="series-genres-field"
            inputId="series-genres"
            testId="series-genres"
            [label]="t('books.series.mainGenres')"
            [value]="genres()"
            (valueChange)="genres.set($event)"
          />
        </div>
        <p class="hint series-genres-hint">{{ t('books.series.genresHint') }}</p>
        @if (problem(); as error) {
          <p class="note save-err" role="alert">{{ t(error) }}</p>
        }
        <div class="series-panel-actions">
          <button
            type="button"
            class="btn primary series-save"
            data-testid="series-save"
            [disabled]="!changed() || saving()"
            (click)="save()"
          >
            {{ t('books.series.save') }}
          </button>
          <button
            type="button"
            class="btn series-step"
            data-testid="series-add-part"
            (click)="addPart()"
          >
            <app-icon name="plus" />{{ t('books.series.nextPart') }}
          </button>
          @if (series()?.books) {
            <button
              type="button"
              class="btn series-step"
              data-testid="series-walk-start"
              [disabled]="!canReorder()"
              [attr.title]="t(canReorder() ? 'books.walk.startHint' : 'books.series.walkSearching')"
              (click)="fillInFromInternet()"
            >
              <app-icon name="search" />{{ t('books.walk.start') }}
            </button>
          }
          @if ((series()?.books ?? 0) > 1) {
            <p class="hint series-order-hint" data-testid="series-order-hint">
              {{ t(canReorder() ? 'books.series.dragHint' : 'books.series.dragHintSearching') }}
            </p>
          }
        </div>
      </section>
      @if (nothingFound(); as search) {
        <div class="empty" data-testid="series-nothing-found">
          <strong>{{ t('books.empty.search.title', { search }) }}</strong>
          <span>{{ t('books.series.searchedInside') }}</span>
          <button type="button" class="btn" (click)="shelfService.changeSearch('')">
            {{ t('books.empty.search.clear') }}
          </button>
        </div>
      }
      <div class="grid series-covers" data-testid="series-books">
        @for (placeholder of loadingBooks() ? placeholders() : []; track $index) {
          <div class="skeleton" aria-hidden="true">
            <div class="sk"></div>
            <div class="ln"></div>
            <div class="ln short"></div>
          </div>
        }
        @for (book of books(); track book.id) {
          <div
            class="drag-cover"
            tabindex="-1"
            data-testid="series-book"
            [attr.draggable]="canReorder() && placeOf(book) >= 0"
            [class.dragging]="dragged() === placeOf(book)"
            [class.drop-here]="isDropTarget(placeOf(book))"
            (dragstart)="startDrag(placeOf(book), $event)"
            (dragend)="endDrag()"
            (dragover)="dragOver(placeOf(book), $event)"
            (drop)="dropOn(placeOf(book), $event)"
            (keydown.alt.arrowleft)="moveByKey(placeOf(book), placeOf(book) - 1, $event)"
            (keydown.alt.arrowup)="moveByKey(placeOf(book), placeOf(book) - 1, $event)"
            (keydown.alt.arrowright)="moveByKey(placeOf(book), placeOf(book) + 1, $event)"
            (keydown.alt.arrowdown)="moveByKey(placeOf(book), placeOf(book) + 1, $event)"
          >
            <app-book-card [book]="book" (opened)="bookDialogService.openBook(book.id ?? '')" />
          </div>
        }
      </div>
    </ng-container>
  `,
  host: { '(window:beforeunload)': 'warnBeforeUnload($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SeriesPanel {
  readonly seriesId = input.required<string>();

  protected readonly shelfService = inject(ShelfService);
  protected readonly bookDialogService = inject(BookDialogService);
  private readonly bookApiService = inject(BookApiService);
  private readonly bookSeriesService = inject(BookSeriesService);
  private readonly bookWalkService = inject(BookWalkService);

  protected readonly books = computed(() =>
    this.shelfService.loadedSeries() === this.seriesId()
      ? this.shelfService.books().filter((book) => book.details?.series?.id === this.seriesId())
      : [],
  );
  protected readonly loadingBooks = computed(
    () => this.shelfService.loadedSeries() !== this.seriesId(),
  );
  protected readonly nothingFound = computed(() => {
    const searching = this.loadingBooks() || this.shelfService.loading();
    return !searching && this.books().length === 0 ? this.shelfService.search() : '';
  });
  protected readonly placeholders = computed(() =>
    Array.from({ length: this.bookSeriesService.byId(this.seriesId())?.books ?? 0 }),
  );
  protected readonly series = computed(() => this.bookSeriesService.byId(this.seriesId()));
  protected readonly canReorder = computed(() => !this.shelfService.search());
  private readonly savedSeries = computed(() => ({
    series: this.series(),
    discards: this.shelfService.seriesDiscards(),
  }));
  protected readonly name = linkedSignal({
    source: this.savedSeries,
    computation: ({ series }) => series?.name ?? '',
  });
  protected readonly genres = linkedSignal({
    source: this.savedSeries,
    computation: ({ series }) => (series?.mainGenres ?? []).join(', '),
  });
  protected readonly parts = computed(() => partsOf(this.books()));
  protected readonly unnumbered = computed(() => unnumberedOf(this.books()));
  protected readonly dragged = signal<number | null>(null);
  protected readonly dropTarget = signal<number | null>(null);
  protected readonly orderChanged = linkedSignal({
    source: computed(() => ({
      seriesId: this.seriesId(),
      discards: this.shelfService.seriesDiscards(),
    })),
    computation: () => false,
  });
  protected readonly saving = signal(false);
  protected readonly problem = signal<string | null>(null);
  protected readonly changed = computed(() => {
    const series = this.series();
    const genresChanged =
      JSON.stringify(splitList(this.genres())) !== JSON.stringify(series?.mainGenres ?? []);
    return this.name().trim() !== (series?.name ?? '') || genresChanged || this.orderChanged();
  });

  constructor() {
    effect(() => {
      const unsaved = this.changed() ? (this.series()?.name ?? '') : null;
      this.shelfService.markUnsavedSeries(unsaved);
    });
    inject(DestroyRef).onDestroy(() => this.shelfService.markUnsavedSeries(null));
  }

  protected warnBeforeUnload(event: BeforeUnloadEvent): void {
    if (this.changed()) {
      event.preventDefault();
    }
  }

  protected placeOf(book: BookSummary): number {
    return placeOf(this.parts(), this.unnumbered(), book);
  }

  protected valueOf(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }

  protected save(): void {
    const series = this.series();
    const mainGenres = splitList(this.genres());
    const genresChanged = JSON.stringify(mainGenres) !== JSON.stringify(series?.mainGenres ?? []);
    const change = {
      name: this.name().trim() !== series?.name ? this.name().trim() : undefined,
      mainGenres: genresChanged ? mainGenres : undefined,
      parts: this.orderChanged() ? this.partIds() : undefined,
      unnumbered: this.orderChanged() ? this.unnumberedIds() : undefined,
    };
    this.saving.set(true);
    this.bookApiService.patchSeries(this.seriesId(), change).subscribe({
      next: () => this.afterSave(),
      error: (error: unknown) => this.fail(error),
    });
  }

  protected isDropTarget(index: number): boolean {
    const dragged = this.dragged();
    return (
      dragged !== null &&
      dragged !== index &&
      this.dropTarget() === index &&
      this.canSwap(dragged, index)
    );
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
    const dragged = this.dragged();
    if (dragged === null || !this.canSwap(dragged, index)) {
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
    if (from !== null && from !== index && this.canSwap(from, index)) {
      this.move(from, index);
    }
  }

  protected moveByKey(from: number, to: number, event: Event): void {
    event.preventDefault();
    if (this.canSwap(from, to)) {
      this.move(from, to);
    }
  }

  protected fillInFromInternet(): void {
    const books = this.books().map((book) => ({ id: book.id ?? '', title: book.title ?? '' }));
    const seriesName = this.series()?.name ?? '';
    this.bookWalkService.start({ kind: 'series', seriesName }, books);
  }

  protected addPart(): void {
    const series = this.series();
    const color = STARTING_COVER_COLORS[Math.floor(Math.random() * STARTING_COVER_COLORS.length)];
    const seriesToContinue = {
      id: this.seriesId(),
      name: series?.name ?? '',
      mainGenres: series?.mainGenres ?? [],
    };
    this.bookDialogService.openNewBook(nextPartDraft(this.books(), seriesToContinue, color));
  }

  private move(from: number, to: number): void {
    if (!this.canReorder()) {
      return;
    }
    const partCount = this.parts().length;
    const reordered =
      from < partCount
        ? reorderedBooks(this.books(), movedPart(this.parts(), from, to))
        : reorderedUnnumbered(
            this.books(),
            movedBook(this.unnumbered(), from - partCount, to - partCount),
          );
    this.shelfService.showInOrder(reordered);
    this.orderChanged.set(true);
    this.problem.set(null);
  }

  private canSwap(from: number, to: number): boolean {
    const placeCount = this.parts().length + this.unnumbered().length;
    return to < placeCount && samePlaceGroup(this.parts().length, from, to);
  }

  private unnumberedIds(): string[] {
    return this.unnumbered().map((book) => book.id ?? '');
  }

  private partIds(): string[][] {
    return this.parts().map((part) => part.books.map((book) => book.id ?? ''));
  }

  private afterSave(): void {
    this.saving.set(false);
    this.orderChanged.set(false);
    this.problem.set(null);
    this.shelfService.refresh();
  }

  private fail(error: unknown): void {
    this.saving.set(false);
    this.problem.set(messageKeyOf(error));
  }
}
