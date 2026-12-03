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
import {
  COPY_STATUSES,
  CopyStatus,
  READING_STATUSES,
  ReadingStatus,
  paletteColorOf,
} from '../data/book-models';
import { BookCover } from '../shared/book-cover';
import { hasPerson, reachableCopy, seriesText } from '../shared/book-labels';
import { ShelfService } from '../shelf/shelf.service';
import { BookDialogService } from './book-dialog.service';
import { ClockService } from '../../core/clock.service';
import { canAddNextVolume, splitList } from './book-draft';
import { BookEditorService } from './book-editor.service';
import { DateField } from './date-field';

const RATINGS = [1, 2, 3, 4, 5];

@Component({
  selector: 'app-book-details',
  imports: [AppIcon, BookCover, DateField, TranslocoDirective],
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
  private readonly clockService = inject(ClockService);
  private readonly shelfService = inject(ShelfService);
  private readonly bookDialogService = inject(BookDialogService);

  protected readonly ratings = RATINGS;
  protected readonly readingStatuses = READING_STATUSES;
  protected readonly descriptionOpen = signal(false);
  protected readonly descriptionClipped = signal(false);
  private readonly description = viewChild<ElementRef<HTMLElement>>('description');

  protected readonly draft = this.editor.draft;
  protected readonly authors = computed(() => splitList(this.draft().authors));
  protected readonly genres = computed(() => splitList(this.draft().genres));
  protected readonly canAddNextVolume = computed(() => canAddNextVolume(this.editor.saved()));
  protected readonly seriesText = seriesText;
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
  protected readonly copyStatuses = computed(() => {
    const saved = this.editor.saved().copy.status;
    return COPY_STATUSES.filter((status) => status !== 'WISHLIST' || saved === 'WISHLIST');
  });
  protected readonly copyHasPerson = computed(() => hasPerson(this.draft().copy.status));
  protected readonly copyInputs = computed(
    () =>
      this.copyHasPerson() &&
      (this.draft().copy.status !== this.editor.saved().copy.status || this.editor.copyEditing()),
  );
  protected readonly personLocked = computed(
    () =>
      this.draft().copy.status === 'RETURNED_TO_OWNER' &&
      this.editor.saved().copy.status === 'BORROWED_FROM',
  );

  protected canChooseCopy(status: CopyStatus): boolean {
    return reachableCopy(this.editor.saved().copy.status).includes(status);
  }

  protected chooseCopy(status: CopyStatus): void {
    const saved = this.editor.saved().copy;
    this.editor.copyEditing.set(false);
    if (status === saved.status) {
      this.editor.changeCopy(saved);
      return;
    }
    const person = status === 'RETURNED_TO_OWNER' ? saved.person : '';
    const since = hasPerson(status) ? this.clockService.today() : '';
    this.editor.changeCopy({ status, person, since });
  }

  protected changePerson(person: string): void {
    this.editor.changeCopy({ ...this.draft().copy, person });
  }

  protected changeSince(since: string): void {
    this.editor.changeCopy({ ...this.draft().copy, since });
  }

  protected chooseReading(status: ReadingStatus): void {
    const saved = this.editor.saved().reading;
    const finishedOn = status === 'FINISHED' && saved.status === 'FINISHED' ? saved.finishedOn : '';
    this.editor.changeReading({ status, finishedOn });
  }

  protected changeFinishedOn(finishedOn: string): void {
    this.editor.changeReading({ ...this.draft().reading, finishedOn });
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

  protected inputValue(event: Event): string {
    return (event.target as HTMLInputElement).value;
  }
}
