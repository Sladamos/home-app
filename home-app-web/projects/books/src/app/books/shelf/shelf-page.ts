import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  Injector,
  OnDestroy,
  TemplateRef,
  afterNextRender,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { SHELF_PAGE_SIZE } from '../data/book-api.service';
import {
  BookShelfFilters,
  BINDINGS,
  BookShelfSort,
  COPY_STATUSES,
  PALETTE_COLORS,
  READING_SHELVES,
  SHELF_SORTS,
} from '../data/book-models';
import { BookDialogService } from '../dialog/book-dialog.service';
import { BookSeriesService } from '../series/book-series.service';
import { SeriesPanel } from '../series/series-panel';
import { BookCard } from './book-card';
import { RandomBook } from './random-book';
import { SeriesStackCard } from './series-stack-card';
import { ShelfHero } from './shelf-hero';
import { ShelfFilterOptionsService } from './shelf-filter-options.service';
import { ShelfService } from './shelf.service';
import { WhenVisible } from './when-visible';
import { AppIcon, HeaderToolsService, LocalFormatService } from '@home-app/shell';

const SEARCH_DELAY_MS = 250;

interface ShownField {
  readonly element: HTMLInputElement | HTMLSelectElement;
  readonly shown: string;
}
const SKELETONS = Array.from({ length: 12 });
const TO_TOP_FROM_PX = 700;

@Component({
  selector: 'app-shelf-page',
  imports: [
    AppIcon,
    BookCard,
    SeriesPanel,
    SeriesStackCard,
    ShelfHero,
    TranslocoDirective,
    WhenVisible,
    RandomBook,
  ],
  templateUrl: './shelf-page.html',
  host: { '(window:scroll)': 'onScroll()' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class ShelfPage implements OnDestroy {
  protected readonly shelfService = inject(ShelfService);
  protected readonly bookDialogService = inject(BookDialogService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly bookSeriesService = inject(BookSeriesService);
  private readonly headerToolsService = inject(HeaderToolsService);
  private readonly injector = inject(Injector);
  private searchTimer: ReturnType<typeof setTimeout> | null = null;

  protected readonly sorts = SHELF_SORTS;
  private readonly shelfFilterOptionsService = inject(ShelfFilterOptionsService);
  protected readonly coverColors = computed(() =>
    this.shelfFilterOptionsService.choiceOf(
      this.shelfFilterOptionsService.colors(),
      this.shelfService.filters().color,
    ),
  );
  protected readonly readingShelves = this.shelfFilterOptionsService.readingShelves;
  protected readonly copyStatuses = computed(() => {
    const chosen = this.shelfService.copyStatus();
    const stocked = COPY_STATUSES.filter(
      (status) => this.shelfService.countOf(status) > 0 || status === chosen,
    );
    return this.shelfFilterOptionsService.choiceOf(stocked, chosen);
  });
  protected readonly bindings = computed(() =>
    this.shelfFilterOptionsService.choiceOf(
      this.shelfFilterOptionsService.bindings(),
      this.shelfService.filters().binding,
    ),
  );
  protected readonly languages = computed(() =>
    this.shelfFilterOptionsService.choiceOf(
      this.shelfFilterOptionsService.languages(),
      this.shelfService.filters().language,
    ),
  );
  protected readonly pageSize = SHELF_PAGE_SIZE;
  protected readonly skeletons = SKELETONS;
  protected readonly showToTop = signal(false);
  protected readonly drawingBook = signal(false);
  private readonly tools = viewChild.required<TemplateRef<unknown>>('tools');
  private readonly shelfTop = viewChild<ElementRef<HTMLElement>>('shelfTop');

  constructor() {
    afterNextRender(() => this.headerToolsService.show(this.tools()));
    effect(() => {
      this.shelfService.scrollRequests();
      afterNextRender(() => window.scrollTo({ top: this.shelfService.scrollTop() }), {
        injector: this.injector,
      });
    });
  }

  ngOnDestroy(): void {
    this.headerToolsService.hide(this.tools());
    this.stopSearchTimer();
    window.scrollTo({ top: 0 });
  }

  protected openSeries(seriesId: string | null): void {
    const opening = this.shelfService.changeFilters({ series: seriesId });
    void opening.then((opened) => {
      if (opened) {
        this.shelfTop()?.nativeElement.scrollIntoView({ block: 'start' });
      }
    });
  }

  protected search(event: Event): void {
    const field = event.target as HTMLInputElement;
    this.stopSearchTimer();
    if (this.shelfService.hasUnsavedSeries()) {
      this.searchAfterLeavingSeries(field);
      return;
    }
    this.searchTimer = setTimeout(
      () => this.shelfService.changeSearch(field.value),
      SEARCH_DELAY_MS,
    );
  }

  protected clearSearch(field: HTMLInputElement): void {
    this.stopSearchTimer();
    field.value = '';
    field.focus();
    if (this.shelfService.hasUnsavedSeries()) {
      this.searchAfterLeavingSeries(field);
      return;
    }
    void this.shelfService.changeSearch('');
  }

  protected sort(event: Event): void {
    const field = { element: event.target as HTMLSelectElement, shown: this.shelfService.sort() };
    const change = this.shelfService.changeSort(field.element.value as BookShelfSort);
    this.showAgainWhenStaying(field, change);
  }

  protected filterByColor(event: Event): void {
    const field = event.target as HTMLSelectElement;
    const color = PALETTE_COLORS.find((candidate) => candidate === field.value) ?? null;
    this.changeFilter(
      { element: field, shown: this.shelfService.filters().color ?? '' },
      { color },
    );
  }

  protected filterByReading(event: Event): void {
    const field = event.target as HTMLSelectElement;
    const reading = READING_SHELVES.find((candidate) => candidate === field.value) ?? null;
    this.changeFilter(
      { element: field, shown: this.shelfService.filters().reading ?? '' },
      { reading },
    );
  }

  protected filterByCopy(event: Event): void {
    const field = event.target as HTMLSelectElement;
    const status = COPY_STATUSES.find((candidate) => candidate === field.value);
    const shown = this.shelfService.copyStatus() ?? '';
    const change = this.shelfService.choose(status ?? 'ALL');
    this.showAgainWhenStaying({ element: field, shown }, change);
  }

  protected filterByBinding(event: Event): void {
    const field = event.target as HTMLSelectElement;
    const binding = BINDINGS.find((candidate) => candidate === field.value) ?? null;
    this.changeFilter(
      { element: field, shown: this.shelfService.filters().binding ?? '' },
      { binding },
    );
  }

  protected filterByLanguage(event: Event): void {
    const field = event.target as HTMLSelectElement;
    const language = field.value || null;
    this.changeFilter(
      { element: field, shown: this.shelfService.filters().language ?? '' },
      { language },
    );
  }

  protected filterBySeries(event: Event): void {
    const field = event.target as HTMLSelectElement;
    const series = field.value || null;
    this.changeFilter(
      { element: field, shown: this.shelfService.filters().series ?? '' },
      { series },
    );
  }

  private changeFilter(field: ShownField, change: Partial<BookShelfFilters>): void {
    const changing = this.shelfService.changeFilters(change);
    this.showAgainWhenStaying(field, changing);
  }

  private searchAfterLeavingSeries(field: HTMLInputElement): void {
    const shown = this.shelfService.search();
    const leaving = this.shelfService.leaveSeries();
    void leaving.then((left) => {
      if (left) {
        this.shelfService.changeSearch(field.value);
      } else {
        field.value = shown;
      }
    });
  }

  private showAgainWhenStaying(field: ShownField, change: Promise<boolean>): void {
    void change.then((changed) => {
      if (!changed) {
        field.element.value = field.shown;
      }
    });
  }

  protected onScroll(): void {
    this.shelfService.scrolledTo(window.scrollY);
    this.showToTop.set(window.scrollY > TO_TOP_FROM_PX);
  }

  protected toTop(): void {
    window.scrollTo({ top: 0, behavior: 'smooth' });
  }

  private stopSearchTimer(): void {
    if (this.searchTimer !== null) {
      clearTimeout(this.searchTimer);
      this.searchTimer = null;
    }
  }
}
