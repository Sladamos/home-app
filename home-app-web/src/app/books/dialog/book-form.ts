import {
  ChangeDetectionStrategy,
  Component,
  computed,
  inject,
  input,
  model,
  output,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { ClockService } from '../../core/clock.service';
import { AppIcon } from '../../shared/app-icon';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import {
  AUTHORSHIPS,
  Authorship,
  BINDINGS,
  COVER_COLORS,
  CopyStatus,
  CoverColor,
  LANGUAGES,
  LIGHT_COVER_COLORS,
  MAX_COVER_COLORS,
  COVER_COLOR_HEX,
} from '../data/book-models';
import { BookCover } from '../shared/book-cover';
import { hasPerson } from '../shared/book-labels';
import { BookDraft, DraftErrors, DraftField, DraftPart, splitList } from './book-draft';
import { DateField } from './date-field';

export type BookFormMode = 'new' | 'edit';
export type DraftTextField =
  | 'title'
  | 'authors'
  | 'genres'
  | 'publisher'
  | 'isbn'
  | 'pages'
  | 'publicationYear'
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
  imports: [AppIcon, BookCover, DateField, TranslocoDirective],
  templateUrl: './book-form.html',
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class BookForm {
  readonly draft = model.required<BookDraft>();
  readonly mode = input.required<BookFormMode>();
  readonly errors = input<DraftErrors>({});
  readonly changed = input<DraftPart[]>([]);
  readonly saving = input(false);
  readonly problem = input<string | null>(null);
  readonly submitted = output();
  readonly cancelled = output();

  private readonly clockService = inject(ClockService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly coverColors = COVER_COLORS;
  protected readonly colorHex = COVER_COLOR_HEX;
  protected readonly lightColors = LIGHT_COVER_COLORS;
  protected readonly authorships = AUTHORSHIPS;
  protected readonly bindings = BINDINGS;
  protected readonly newCopyStatuses = NEW_COPY_STATUSES;
  protected readonly copyWithPerson = computed(() => hasPerson(this.draft().copy.status));
  protected readonly ratings = RATINGS;
  protected readonly firstAuthor = computed(() => splitList(this.draft().authors)[0] ?? '');
  protected readonly languages = computed(() => {
    const chosen = this.draft().language;
    return chosen && !LANGUAGES.includes(chosen) ? [...LANGUAGES, chosen] : LANGUAGES;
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

  protected orderOf(color: CoverColor): number {
    return this.draft().colors.indexOf(color) + 1;
  }

  protected toggleColor(color: CoverColor): void {
    this.draft.update((draft) => {
      const chosen = draft.colors.includes(color);
      if (chosen && draft.colors.length === 1) {
        return draft;
      }
      if (!chosen && draft.colors.length >= MAX_COVER_COLORS) {
        return draft;
      }
      const colors = chosen
        ? draft.colors.filter((candidate) => candidate !== color)
        : [...draft.colors, color];
      return { ...draft, colors };
    });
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

  protected changeFavorite(event: Event): void {
    const favorite = (event.target as HTMLInputElement).checked;
    this.draft.update((draft) => ({ ...draft, favorite }));
  }

  protected changeCopy(event: Event): void {
    const chosen = (event.target as HTMLSelectElement).value;
    const status = NEW_COPY_STATUSES.find((candidate) => candidate === chosen) ?? 'ON_SHELF';
    const since = hasPerson(status) ? this.clockService.today() : '';
    this.draft.update((draft) => ({
      ...draft,
      copy: { status, person: draft.copy.person, since },
    }));
  }

  protected changeCopyPerson(event: Event): void {
    const person = (event.target as HTMLInputElement).value;
    this.draft.update((draft) => ({ ...draft, copy: { ...draft.copy, person } }));
  }

  protected changeCopySince(since: string): void {
    this.draft.update((draft) => ({ ...draft, copy: { ...draft.copy, since } }));
  }

  protected choosePhoto(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (file) {
      const url = URL.createObjectURL(file);
      this.draft.update((draft) => ({ ...draft, photo: { kind: 'chosen', file, url } }));
    }
  }

  protected removePhoto(): void {
    this.draft.update((draft) => ({ ...draft, photo: { kind: 'none' } }));
  }

  protected photoUrl(): string | null {
    const photo = this.draft().photo;
    return photo.kind === 'none' ? null : photo.url;
  }

  protected submit(event: Event): void {
    event.preventDefault();
    this.submitted.emit();
  }
}
