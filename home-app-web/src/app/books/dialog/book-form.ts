import { ChangeDetectionStrategy, Component, computed, input, model, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../../shared/app-icon';
import { BookCover } from '../shared/book-cover';
import { BookDraft, DraftErrors, DraftField, DraftPart, splitList } from './book-draft';

export type BookFormMode = 'new' | 'edit';
export type DraftTextField =
  'title' | 'authors' | 'genres' | 'publisher' | 'isbn' | 'pages' | 'description';

export const COVER_PALETTE: readonly string[] = [
  '#6d28d9',
  '#7e2a5a',
  '#8b1e2d',
  '#b4532a',
  '#b8891a',
  '#1f5f4a',
  '#1d5e78',
  '#253a7a',
  '#2f3240',
  '#8a7556',
];

const RATINGS = [1, 2, 3, 4, 5];

@Component({
  selector: 'app-book-form',
  imports: [AppIcon, BookCover, TranslocoDirective],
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

  protected readonly palette = COVER_PALETTE;
  protected readonly ratings = RATINGS;
  protected readonly firstAuthor = computed(() => splitList(this.draft().authors)[0] ?? '');
  protected readonly customColor = computed(() => !COVER_PALETTE.includes(this.draft().color));

  protected errorOf(field: DraftField): string | undefined {
    return this.errors()[field];
  }

  protected changeText(field: DraftTextField, event: Event): void {
    const value = (event.target as HTMLInputElement).value;
    this.draft.update((draft) => ({ ...draft, [field]: value }));
  }

  protected changeColor(color: string): void {
    this.draft.update((draft) => ({ ...draft, color }));
  }

  protected changeColorFrom(event: Event): void {
    this.changeColor((event.target as HTMLInputElement).value);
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
    const status =
      (event.target as HTMLSelectElement).value === 'WISHLIST' ? 'WISHLIST' : 'ON_SHELF';
    this.draft.update((draft) => ({ ...draft, copy: { status, person: '', since: '' } }));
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
