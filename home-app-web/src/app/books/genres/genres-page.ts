import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { ConfirmService } from '../../core/confirm/confirm.service';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { ToastService } from '../../core/toast/toast.service';
import { AppIcon } from '../../shared/app-icon';
import { BookApiService } from '../data/book-api.service';
import { GenreView } from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { BookSeriesService } from '../series/book-series.service';
import { ShelfService } from '../shelf/shelf.service';
import { BookGenreService } from './book-genre.service';
import { Lookalike, genreKeyOf, lookalikeOf } from './genre-match';

@Component({
  selector: 'app-genres-page',
  imports: [AppIcon, RouterLink, TranslocoDirective],
  templateUrl: './genres-page.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class GenresPage {
  protected readonly bookGenreService = inject(BookGenreService);
  protected readonly localFormatService = inject(LocalFormatService);
  private readonly bookApiService = inject(BookApiService);
  private readonly shelfService = inject(ShelfService);
  private readonly bookSeriesService = inject(BookSeriesService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);

  protected readonly editing = signal<string | null>(null);
  protected readonly newName = signal('');
  protected readonly busy = signal(false);
  protected readonly problem = signal<string | null>(null);
  protected readonly genres = this.bookGenreService.genres;
  protected readonly nameOwner = computed(() => {
    const key = genreKeyOf(this.newName());
    return this.genres().find(
      (genre) => genre.id !== this.editing() && genreKeyOf(genre.name ?? '') === key,
    );
  });
  protected readonly canRename = computed(() => {
    const edited = this.genres().find((genre) => genre.id === this.editing());
    const name = this.newName().trim();
    return !!genreKeyOf(name) && name !== edited?.name && !this.nameOwner() && !this.busy();
  });

  constructor() {
    this.bookGenreService.load();
  }

  protected othersThan(genre: GenreView): GenreView[] {
    return this.genres().filter((other) => other.id !== genre.id);
  }

  protected lookalikeOf(genre: GenreView): GenreView | undefined {
    const lookalike: Lookalike | undefined = lookalikeOf(genre.name ?? '', this.othersThan(genre));
    const similar = this.genres().find((other) => other.name === lookalike?.genre);
    return similar && (similar.books ?? 0) >= (genre.books ?? 0) ? similar : undefined;
  }

  protected startRenaming(genre: GenreView): void {
    this.problem.set(null);
    this.editing.set(genre.id ?? null);
    this.newName.set(genre.name ?? '');
  }

  protected cancelRenaming(): void {
    this.editing.set(null);
  }

  protected changeName(event: Event): void {
    this.newName.set((event.target as HTMLInputElement).value);
  }

  protected rename(genre: GenreView): void {
    if (!this.canRename()) {
      return;
    }
    const name = this.newName().trim();
    this.busy.set(true);
    this.bookApiService.renameGenre(genre.id ?? '', name).subscribe({
      next: () => {
        this.toastService.show({
          messageKey: 'books.genres.page.renamed',
          params: { from: genre.name ?? '', to: name },
        });
        this.editing.set(null);
        this.afterChange();
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  protected factorText(factor: number | undefined): string {
    return (factor ?? 1).toFixed(1);
  }

  protected changeFactor(genre: GenreView, event: Event): void {
    const field = event.target as HTMLInputElement;
    const factor = Number(field.value.replace(',', '.'));
    if (!field.value || Number.isNaN(factor) || factor < 0.1 || factor > 3) {
      field.value = this.factorText(genre.readingFactor);
      this.problem.set('book.validation.readingFactor');
      return;
    }
    this.saveFactor(genre, factor);
  }

  protected saveFactor(genre: GenreView, factor: number): void {
    this.busy.set(true);
    this.bookApiService.changeReadingFactor(genre.id ?? '', factor).subscribe({
      next: () => {
        this.toastService.show({
          messageKey: 'books.genres.page.readingFactorSaved',
          params: {
            genre: genre.name ?? '',
            factor: this.localFormatService.number(factor, 1),
          },
        });
        this.busy.set(false);
        this.problem.set(null);
        this.bookGenreService.load();
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  protected chooseMergeTarget(genre: GenreView, event: Event): void {
    const select = event.target as HTMLSelectElement;
    const target = this.genres().find((other) => other.id === select.value);
    select.value = '';
    if (target) {
      this.askToMerge(genre, target);
    }
  }

  protected askToMerge(genre: GenreView, into: GenreView): void {
    const books = genre.books ?? 0;
    this.confirmService.ask({
      titleKey: 'books.genres.page.merge.title',
      textKey: this.localFormatService.pluralKey('books.genres.page.merge.text', books),
      params: {
        count: books,
        from: genre.name ?? '',
        into: into.name ?? '',
        factor: this.localFormatService.number(into.readingFactor ?? 1, 1),
      },
      cancelKey: 'app.cancel',
      confirmKey: 'books.genres.page.merge.ok',
      danger: false,
      onConfirm: () => this.merge(genre, into),
    });
  }

  private merge(genre: GenreView, into: GenreView): void {
    this.busy.set(true);
    this.bookApiService.mergeGenre(genre.id ?? '', into.id ?? '').subscribe({
      next: () => {
        this.toastService.show({
          messageKey: 'books.genres.page.merged',
          params: { from: genre.name ?? '', into: into.name ?? '' },
        });
        this.editing.set(null);
        this.afterChange();
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  private afterChange(): void {
    this.busy.set(false);
    this.problem.set(null);
    this.bookGenreService.load();
    this.bookSeriesService.load();
    this.shelfService.refresh();
  }

  private fail(error: unknown): void {
    this.busy.set(false);
    this.problem.set(messageKeyOf(error));
  }
}
