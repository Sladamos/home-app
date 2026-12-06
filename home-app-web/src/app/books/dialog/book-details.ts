import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  afterRenderEffect,
  computed,
  effect,
  inject,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { AppIcon } from '../../shared/app-icon';
import { paletteColorOf } from '../data/book-models';
import { BookCover } from '../shared/book-cover';
import { seriesText, titleWithVolume } from '../shared/book-labels';
import { ShelfService } from '../shelf/shelf.service';
import { BookDialogService } from './book-dialog.service';
import { canAddNextVolume, splitList } from './book-draft';
import { BookEditorService } from './book-editor.service';
import { BookState } from './book-state';

const RATINGS = [1, 2, 3, 4, 5];

@Component({
  selector: 'app-book-details',
  imports: [AppIcon, BookCover, BookState, TranslocoDirective],
  templateUrl: './book-details.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BookDetails {
  protected readonly editor = inject(BookEditorService);
  protected readonly localFormatService = inject(LocalFormatService);
  private readonly shelfService = inject(ShelfService);
  private readonly bookDialogService = inject(BookDialogService);

  protected readonly ratings = RATINGS;
  protected readonly descriptionOpen = signal(false);
  protected readonly descriptionClipped = signal(false);
  private readonly description = viewChild<ElementRef<HTMLElement>>('description');

  protected readonly draft = this.editor.draft;
  protected readonly authors = computed(() => splitList(this.draft().authors));
  protected readonly genres = computed(() => splitList(this.draft().genres));
  protected readonly canAddNextVolume = computed(() => canAddNextVolume(this.editor.saved()));
  protected readonly seriesText = seriesText;
  protected readonly titleWithVolume = titleWithVolume;
  protected readonly savedSeries = computed(() => {
    const saved = this.editor.saved();
    const series = saved.series;
    const volumeNumber = saved.volumeNumber ? Number(saved.volumeNumber) : undefined;
    const volumeCount = saved.volumeCount ? Number(saved.volumeCount) : undefined;
    return {
      seriesId: series.id,
      details: {
        series: series.id
          ? {
              id: series.id,
              name: series.name,
              slot: series.slot,
              part: series.part ? Number(series.part) : undefined,
            }
          : undefined,
        edition: { volumeNumber, volumeCount },
      },
    };
  });

  protected showSeries(seriesId: string): void {
    this.shelfService.changeFilters({ series: seriesId });
    this.bookDialogService.close();
  }
  protected readonly longDescription = computed(
    () => this.descriptionOpen() || this.descriptionClipped(),
  );

  constructor() {
    effect((onCleanup) => {
      const paragraph = this.description()?.nativeElement;
      if (!paragraph) {
        this.descriptionClipped.set(false);
        return;
      }
      const watcher = new ResizeObserver(() => this.measureDescription(paragraph));
      watcher.observe(paragraph);
      onCleanup(() => watcher.disconnect());
    });
    afterRenderEffect(() => {
      this.draft();
      this.descriptionOpen();
      const paragraph = this.description()?.nativeElement;
      if (paragraph) {
        this.measureDescription(paragraph);
      }
    });
  }

  private measureDescription(paragraph: HTMLElement): void {
    if (!this.descriptionOpen()) {
      this.descriptionClipped.set(paragraph.scrollHeight > paragraph.clientHeight + 1);
    }
  }
  protected rate(rating: number | null): void {
    this.editor.changeDraft({ ...this.draft(), rating });
  }

  protected toggleFavorite(): void {
    this.editor.changeDraft({ ...this.draft(), favorite: !this.draft().favorite });
  }

  protected colorName(): string {
    const paletteColor = paletteColorOf(this.draft().color);
    return paletteColor ? `books.color.${paletteColor}` : 'books.color.custom';
  }

  protected photoUrl(): string | null {
    const photo = this.draft().photo;
    return photo.kind === 'none' ? null : photo.url;
  }
}
