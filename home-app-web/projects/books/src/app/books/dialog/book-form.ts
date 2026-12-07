import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  model,
  OnInit,
  output,
  signal,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import {
  AUTHORSHIPS,
  Authorship,
  BINDINGS,
  CopyStatus,
  LANGUAGES,
  PALETTE_COLORS,
  PALETTE_HEX,
  READING_STATUSES,
  ReadingStatus,
  SERIES_SLOTS,
  isLightColor,
  paletteColorOf,
} from '../data/book-models';
import { BookPublisherService } from '../publishers/book-publisher.service';
import { BookSeriesService } from '../series/book-series.service';
import { BookCover } from '../shared/book-cover';
import { hasPerson } from '../shared/book-labels';
import {
  BookDraft,
  DraftErrors,
  DraftField,
  DraftPart,
  SeriesDraft,
  inSeries,
  isbnValid,
  numberedSlot,
  splitList,
} from './book-draft';
import { GenreField } from '../genres/genre-field';
import { BookState } from './book-state';
import { DateField } from './date-field';
import { CoverPhotoPanel } from '../lookup/cover-photo-panel';
import { IsbnCandidatesPanel } from '../lookup/isbn-candidates-panel';
import { IsbnLookupPanel } from '../lookup/isbn-lookup-panel';
import { PhoneCoverPanel } from '../scanner/phone-cover-panel';
import { PhoneScannerService } from '../scanner/phone-scanner.service';
import { AppIcon, ClockService, LocalFormatService, ToastService } from '@home-app/shell';

export type BookFormMode = 'new' | 'edit';
export type DraftTextField =
  | 'title'
  | 'authors'
  | 'publisher'
  | 'isbn'
  | 'pages'
  | 'publicationYear'
  | 'volumeNumber'
  | 'volumeCount'
  | 'description';

const RATINGS = [1, 2, 3, 4, 5];
const NEW_COPY_STATUSES: readonly CopyStatus[] = [
  'ON_SHELF',
  'LENT_TO',
  'BORROWED_FROM',
  'WISHLIST',
];

@Component({
  selector: 'app-book-form',
  imports: [
    AppIcon,
    BookCover,
    BookState,
    CoverPhotoPanel,
    DateField,
    GenreField,
    IsbnCandidatesPanel,
    IsbnLookupPanel,
    PhoneCoverPanel,
    TranslocoDirective,
  ],
  templateUrl: './book-form.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BookForm implements OnInit {
  readonly draft = model.required<BookDraft>();
  readonly mode = input.required<BookFormMode>();
  readonly errors = input<DraftErrors>({});
  readonly changed = input<DraftPart[]>([]);
  readonly saving = input(false);
  readonly problem = input<string | null>(null);
  readonly lookUpAtStart = input(false);
  readonly walking = input(false);
  readonly submitted = output();
  readonly cancelled = output();
  readonly lookupStarted = output();

  private readonly clockService = inject(ClockService);
  private readonly toastService = inject(ToastService);
  protected readonly phoneScannerService = inject(PhoneScannerService);
  protected readonly localFormatService = inject(LocalFormatService);
  protected readonly bookSeriesService = inject(BookSeriesService);
  protected readonly bookPublisherService = inject(BookPublisherService);

  protected readonly paletteColors = PALETTE_COLORS;
  protected readonly paletteHex = PALETTE_HEX;
  protected readonly isLightColor = isLightColor;
  protected readonly authorships = AUTHORSHIPS;
  protected readonly bindings = BINDINGS;
  protected readonly newCopyStatuses = NEW_COPY_STATUSES;
  protected readonly readingStatuses = READING_STATUSES;
  protected readonly copyWithPerson = computed(() => hasPerson(this.draft().copy.status));
  protected readonly ratings = RATINGS;
  protected readonly seriesSlots = SERIES_SLOTS;
  protected readonly inSeries = computed(() => inSeries(this.draft()));
  protected readonly numberedSlot = computed(() => numberedSlot(this.draft().series.slot));
  protected readonly firstAuthor = computed(() => splitList(this.draft().authors)[0] ?? '');
  protected readonly languages = computed(() => {
    const chosen = this.draft().language;
    return chosen && !LANGUAGES.includes(chosen) ? [...LANGUAGES, chosen] : LANGUAGES;
  });
  protected readonly lookupOpen = signal(false);
  protected readonly canLookUp = computed(() => isbnValid(this.draft().isbn));
  protected readonly candidatesOpen = signal(false);
  protected readonly choosingPhoto = signal(false);
  protected readonly phoneCoverOpen = signal(false);
  protected readonly photoSearchWords = computed(() => {
    const draft = this.draft();
    return [
      draft.title.trim(),
      this.firstAuthor(),
      draft.publisher.trim(),
      draft.series.name.trim(),
    ];
  });
  protected readonly canFindIsbn = computed(() => {
    const draft = this.draft();
    return !draft.isbn.trim() && !!draft.title.trim();
  });
  protected readonly publicationStartMonth = computed(() => {
    const year = this.draft().publicationYear.trim();
    return /^\d{4}$/.test(year) ? `${year}-01` : null;
  });

  protected errorOf(field: DraftField): string | undefined {
    return this.errors()[field];
  }

  protected changeText(field: DraftTextField, event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.draft.update((draft) => ({ ...draft, [field]: value }));
  }

  protected changeGenres(genres: string): void {
    this.draft.update((draft) => ({ ...draft, genres }));
  }

  protected changeSeriesName(event: Event): void {
    const name = (event.target as HTMLInputElement).value;
    const known = this.bookSeriesService.named(name);
    this.draft.update((draft) => {
      const genres =
        known && !draft.genres.trim() ? (known.mainGenres ?? []).join(', ') : draft.genres;
      return { ...draft, genres, series: { ...draft.series, name, id: known?.id ?? '' } };
    });
  }

  protected changeSeriesSlot(event: Event): void {
    const chosen = (event.target as HTMLSelectElement).value;
    const slot = SERIES_SLOTS.find((candidate) => candidate === chosen) ?? 'PART';
    this.changeSeries({ slot });
  }

  protected changeSeriesPart(event: Event): void {
    const part = (event.target as HTMLInputElement).value;
    this.changeSeries({ part });
  }

  private changeSeries(change: Partial<SeriesDraft>): void {
    this.draft.update((draft) => ({ ...draft, series: { ...draft.series, ...change } }));
  }

  protected changeColor(color: string): void {
    this.draft.update((draft) => ({ ...draft, color }));
  }

  protected changeColorFrom(event: Event): void {
    this.changeColor((event.target as HTMLInputElement).value);
  }

  protected customColor(): boolean {
    return !paletteColorOf(this.draft().color);
  }

  protected changeAuthorship(event: Event): void {
    const chosen = (event.target as HTMLSelectElement).value;
    const authorship: Authorship = AUTHORSHIPS.find((candidate) => candidate === chosen) ?? 'NAMED';
    this.draft.update((draft) => ({ ...draft, authorship }));
  }

  protected changeBinding(event: Event): void {
    const chosen = (event.target as HTMLSelectElement).value;
    const binding = BINDINGS.find((candidate) => candidate === chosen) ?? null;
    this.draft.update((draft) => ({ ...draft, binding }));
  }

  protected changeLanguage(event: Event): void {
    const language = (event.target as HTMLSelectElement).value;
    this.draft.update((draft) => ({ ...draft, language }));
  }

  protected changeFilmCover(event: Event): void {
    const filmCover = (event.target as HTMLInputElement).checked;
    this.draft.update((draft) => ({ ...draft, filmCover }));
  }

  protected changePublicationDate(publicationDate: string): void {
    this.draft.update((draft) => ({
      ...draft,
      publicationDate,
      publicationYear: publicationDate ? publicationDate.slice(0, 4) : draft.publicationYear,
    }));
  }

  protected changeRating(event: Event): void {
    const value = (event.target as HTMLSelectElement).value;
    this.draft.update((draft) => ({ ...draft, rating: value ? Number(value) : null }));
  }

  protected toggleFavorite(): void {
    this.draft.update((draft) => ({ ...draft, favorite: !draft.favorite }));
  }

  protected chooseCopy(status: CopyStatus): void {
    const since = hasPerson(status) ? this.clockService.today() : '';
    this.draft.update((draft) => ({
      ...draft,
      copy: { status, person: draft.copy.person, since },
    }));
  }

  protected chooseReading(status: ReadingStatus): void {
    const finishedOn = status === 'FINISHED' ? this.clockService.today() : '';
    this.draft.update((draft) => ({ ...draft, reading: { status, finishedOn } }));
  }

  protected changeFinishedOn(finishedOn: string): void {
    this.draft.update((draft) => ({ ...draft, reading: { ...draft.reading, finishedOn } }));
  }

  protected changeCopyPerson(event: Event): void {
    const person = (event.target as HTMLInputElement).value;
    this.draft.update((draft) => ({ ...draft, copy: { ...draft.copy, person } }));
  }

  protected changeCopySince(since: string): void {
    this.draft.update((draft) => ({ ...draft, copy: { ...draft.copy, since } }));
  }

  protected openPhotoSources(): void {
    this.choosingPhoto.set(true);
  }

  protected closePhotoSources(): void {
    this.choosingPhoto.set(false);
  }

  protected usePhoto(file: Blob): void {
    const url = URL.createObjectURL(file);
    this.draft.update((draft) => ({ ...draft, photo: { kind: 'chosen', file, url } }));
    this.choosingPhoto.set(false);
  }

  protected openPhoneCover(): void {
    this.choosingPhoto.set(false);
    this.phoneCoverOpen.set(true);
  }

  protected closePhoneCover(): void {
    this.phoneCoverOpen.set(false);
  }

  protected usePhoneCover(file: Blob): void {
    this.usePhoto(file);
    this.phoneCoverOpen.set(false);
    this.toastService.show({ messageKey: 'books.phoneCover.received' });
  }

  protected removePhoto(): void {
    this.draft.update((draft) => ({ ...draft, photo: { kind: 'none' } }));
  }

  protected photoUrl(): string | null {
    const photo = this.draft().photo;
    return photo.kind === 'none' ? null : photo.url;
  }

  ngOnInit(): void {
    this.bookPublisherService.load();
    if (!this.lookUpAtStart()) {
      return;
    }
    if (this.canLookUp()) {
      this.lookupOpen.set(true);
      this.lookupStarted.emit();
    } else if (this.canFindIsbn()) {
      this.candidatesOpen.set(true);
      this.lookupStarted.emit();
    }
  }

  protected openCandidates(): void {
    this.candidatesOpen.set(true);
  }

  protected chooseCandidate(isbn: string): void {
    this.draft.update((draft) => ({ ...draft, isbn }));
    this.candidatesOpen.set(false);
    this.lookupOpen.set(true);
  }

  protected closeCandidates(): void {
    this.candidatesOpen.set(false);
  }

  protected openLookup(): void {
    if (this.canLookUp()) {
      this.lookupOpen.set(true);
    }
  }

  protected applyLookup(draft: BookDraft): void {
    this.draft.set(draft);
    this.lookupOpen.set(false);
  }

  protected closeLookup(): void {
    this.lookupOpen.set(false);
  }

  protected submit(event: Event): void {
    event.preventDefault();
    this.submitted.emit();
  }
}
