import {
  ChangeDetectionStrategy,
  Component,
  ElementRef,
  computed,
  inject,
  input,
  linkedSignal,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { BookGenreService } from './book-genre.service';
import { Lookalike, genreKeyOf, genreSuggestions, lookalikeOf, storedGenreOf } from './genre-match';

const SEPARATOR = ', ';

@Component({
  selector: 'app-genre-field',
  imports: [TranslocoDirective],
  host: { class: 'f genre-field' },
  template: `
    <ng-container *transloco="let t">
      <label [for]="inputId()">{{ label() }}</label>
      <input
        #field
        autocomplete="off"
        [id]="inputId()"
        [attr.data-testid]="testId()"
        [attr.aria-describedby]="inputId() + '-suggestions'"
        [value]="text()"
        (focus)="focused.set(true)"
        (blur)="leave()"
        (input)="type($event)"
        (keydown.tab)="acceptFirst($event)"
      />
      <div class="genre-suggestions-anchor" [id]="inputId() + '-suggestions'" aria-live="polite">
        @if (suggestions().length) {
          <div class="genre-suggestions" data-testid="genre-suggestions">
            @for (genre of suggestions(); track genre; let first = $first) {
              <button
                type="button"
                class="genre-suggestion"
                [class.first]="first"
                (mousedown)="$event.preventDefault()"
                (click)="accept(genre)"
              >
                {{ genre }}
                @if (first) {
                  <kbd>{{ t('books.genres.tabKey') }}</kbd>
                }
              </button>
            }
          </div>
        }
      </div>
      @if (lookalike(); as typo) {
        <span class="genre-typo" data-testid="genre-typo">
          {{ t('books.genres.newGenre', { typed: typo.typed }) }}
          <button type="button" class="link-btn" (click)="useKnown(typo)">
            {{ t('books.genres.useKnown', { genre: typo.genre }) }}
          </button>
        </span>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GenreField {
  private readonly bookGenreService = inject(BookGenreService);
  private readonly field = viewChild.required<ElementRef<HTMLInputElement>>('field');

  readonly label = input.required<string>();
  readonly inputId = input.required<string>();
  readonly testId = input<string | null>(null);
  readonly value = input.required<string>();
  readonly valueChange = output<string>();

  protected readonly focused = signal(false);
  protected readonly text = linkedSignal(() => this.value());
  private readonly typedParts = computed(() => this.text().split(','));
  private readonly finishedParts = computed(() =>
    this.focused() ? this.typedParts().slice(0, -1) : this.typedParts(),
  );
  protected readonly suggestions = computed(() => {
    const parts = this.typedParts();
    const fragment = parts[parts.length - 1];
    return this.focused()
      ? genreSuggestions(fragment, this.bookGenreService.genres(), parts.slice(0, -1))
      : [];
  });
  protected readonly lookalike = computed(() =>
    this.finishedParts()
      .map((part) => lookalikeOf(part, this.bookGenreService.genres()))
      .find((typo): typo is Lookalike => typo !== undefined),
  );

  constructor() {
    this.bookGenreService.load();
  }

  protected type(event: Event): void {
    this.change((event.target as HTMLInputElement).value);
  }

  protected acceptFirst(event: Event): void {
    const first = this.suggestions()[0];
    if (!first) {
      return;
    }
    event.preventDefault();
    this.accept(first);
  }

  protected accept(genre: string): void {
    const finished = this.typedParts()
      .slice(0, -1)
      .map((part) => part.trim())
      .filter((part) => part.length > 0);
    const typed = [...finished, genre].join(SEPARATOR) + SEPARATOR;
    this.field().nativeElement.value = typed;
    this.change(typed);
    this.field().nativeElement.focus();
  }

  protected leave(): void {
    this.focused.set(false);
    const tidied = this.tidied(this.typedParts());
    if (tidied !== this.text()) {
      this.change(tidied);
    }
  }

  protected useKnown(typo: Lookalike): void {
    const parts = this.typedParts().map((part) => (part.trim() === typo.typed ? typo.genre : part));
    this.change(this.tidied(parts));
  }

  private change(typed: string): void {
    this.text.set(typed);
    this.valueChange.emit(typed);
  }

  private tidied(parts: readonly string[]): string {
    const known = this.bookGenreService.genres();
    const seen = new Set<string>();
    return parts
      .map((part) => part.trim())
      .filter((part) => part.length > 0)
      .map((part) => storedGenreOf(part, known) ?? part)
      .filter((part) => {
        const key = genreKeyOf(part);
        const first = !seen.has(key);
        seen.add(key);
        return first;
      })
      .join(SEPARATOR);
  }
}
