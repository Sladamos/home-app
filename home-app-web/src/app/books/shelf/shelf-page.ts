import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  OnDestroy,
  TemplateRef,
  afterNextRender,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { HeaderToolsService } from '../../core/header-tools.service';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { AppIcon } from '../../shared/app-icon';
import { SHELF_PAGE_SIZE } from '../data/book-api.service';
import {
  BINDINGS,
  BookShelf,
  BookShelfSort,
  PALETTE_COLORS,
  LANGUAGES,
  SHELF_SORTS,
} from '../data/book-models';
import { BookDialogService } from '../dialog/book-dialog.service';
import { BookSeriesService } from '../series/book-series.service';
import { SeriesPanel } from '../series/series-panel';
import { BookCard } from './book-card';
import { SeriesStackCard } from './series-stack-card';
import { ShelfHero } from './shelf-hero';
import { ShelfService } from './shelf.service';
import { WhenVisible } from './when-visible';

const SEARCH_DELAY_MS = 250;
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
  private searchTimer: ReturnType<typeof setTimeout> | null = null;

  protected readonly sorts = SHELF_SORTS;
  protected readonly coverColors = PALETTE_COLORS;
  protected readonly bindings = BINDINGS;
  protected readonly languages = LANGUAGES;
  protected readonly pageSize = SHELF_PAGE_SIZE;
  protected readonly skeletons = SKELETONS;
  protected readonly showToTop = signal(false);
  private readonly tools = viewChild.required<TemplateRef<unknown>>('tools');
  private readonly shelfTop = viewChild<ElementRef<HTMLElement>>('shelfTop');

  constructor() {
    afterNextRender(() => this.headerToolsService.show(this.tools()));
  }

  ngOnDestroy(): void {
    this.headerToolsService.hide(this.tools());
    this.stopSearchTimer();
  }

  protected openSeries(seriesId: string | null): void {
    this.shelfService.changeFilters({ series: seriesId });
    this.shelfTop()?.nativeElement.scrollIntoView({ block: 'start' });
  }

  protected search(event: Event): void {
    const text = (event.target as HTMLInputElement).value;
    this.stopSearchTimer();
    this.searchTimer = setTimeout(() => this.shelfService.changeSearch(text), SEARCH_DELAY_MS);
  }

  protected sort(event: Event): void {
    this.shelfService.changeSort((event.target as HTMLSelectElement).value as BookShelfSort);
  }

  protected filterByColor(event: Event): void {
    const chosen = (event.target as HTMLSelectElement).value;
    const color = PALETTE_COLORS.find((candidate) => candidate === chosen) ?? null;
    this.shelfService.changeFilters({ color });
  }

  protected filterByBinding(event: Event): void {
    const chosen = (event.target as HTMLSelectElement).value;
    const binding = BINDINGS.find((candidate) => candidate === chosen) ?? null;
    this.shelfService.changeFilters({ binding });
  }

  protected filterByLanguage(event: Event): void {
    const language = (event.target as HTMLSelectElement).value || null;
    this.shelfService.changeFilters({ language });
  }

  protected filterBySeries(event: Event): void {
    const series = (event.target as HTMLSelectElement).value || null;
    this.shelfService.changeFilters({ series });
  }

  protected choose(shelf: BookShelf): void {
    this.shelfService.choose(shelf);
  }

  protected onScroll(): void {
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
