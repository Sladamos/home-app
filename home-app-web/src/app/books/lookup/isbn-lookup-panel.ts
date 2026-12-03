import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { AppIcon } from '../../shared/app-icon';
import { BookApiService } from '../data/book-api.service';
import { BookLookup } from '../data/book-models';
import { BookDraft } from '../dialog/book-draft';
import { BookGenreService } from '../genres/book-genre.service';
import { BookSeriesService } from '../series/book-series.service';
import {
  GenreChoice,
  LookupRow,
  appliedLookup,
  chosenCount,
  genreChoicesOf,
  lookupRowsOf,
} from './lookup-proposal';

type LookupState = 'loading' | 'ready' | 'failed';

@Component({
  selector: 'app-isbn-lookup-panel',
  imports: [A11yModule, AppIcon, TranslocoDirective],
  templateUrl: './isbn-lookup-panel.html',
  host: { '(click)': 'onScrimClick($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class IsbnLookupPanel implements OnInit {
  readonly draft = input.required<BookDraft>();
  readonly applied = output<BookDraft>();
  readonly closed = output();

  protected readonly localFormatService = inject(LocalFormatService);
  private readonly translocoService = inject(TranslocoService);
  private readonly bookApiService = inject(BookApiService);
  private readonly bookGenreService = inject(BookGenreService);
  private readonly bookSeriesService = inject(BookSeriesService);

  protected readonly state = signal<LookupState>('loading');
  protected readonly lookup = signal<BookLookup | null>(null);
  protected readonly rows = signal<LookupRow[]>([]);
  protected readonly genres = signal<GenreChoice[]>([]);
  protected readonly coverFound = signal(false);
  protected readonly coverChosen = signal(false);
  protected readonly coverBroken = signal(false);
  protected readonly applying = signal(false);
  protected readonly problem = signal<string | null>(null);
  protected readonly isbn = computed(() => this.draft().isbn.trim());
  protected readonly coverUrl = computed(() => this.bookApiService.lookupCoverUrl(this.isbn()));
  protected readonly found = computed(
    () => this.lookup()?.sources?.some((source) => source.status === 'FOUND') ?? false,
  );
  protected readonly offersSomething = computed(
    () => this.rows().length > 0 || this.genres().length > 0 || this.showsCover(),
  );
  protected readonly showsCover = computed(() => this.coverFound() && !this.coverBroken());
  protected readonly count = computed(() =>
    chosenCount(
      { rows: this.rows(), genres: this.genres() },
      this.coverChosen() && this.showsCover(),
    ),
  );

  ngOnInit(): void {
    this.bookGenreService.load();
    this.bookApiService.lookUpIsbn(this.isbn()).subscribe({
      next: (lookup) => this.show(lookup),
      error: () => this.state.set('failed'),
    });
  }

  private show(lookup: BookLookup): void {
    const draft = this.draft();
    const proposal = lookup.proposal ?? {};
    this.lookup.set(lookup);
    this.rows.set(lookupRowsOf(draft, proposal));
    this.genres.set(genreChoicesOf(draft, proposal, this.bookGenreService.genres()));
    this.coverFound.set(proposal.cover ?? false);
    this.coverChosen.set(draft.photo.kind === 'none');
    this.state.set('ready');
  }

  protected toggleRow(index: number): void {
    this.updateRow(index, (row) => ({ ...row, chosen: !row.chosen }));
  }

  protected changeValue(index: number, event: Event): void {
    const value = (event.target as HTMLInputElement | HTMLTextAreaElement).value;
    this.updateRow(index, (row) => ({ ...row, value, chosen: true }));
  }

  protected changePart(index: number, event: Event): void {
    const part = (event.target as HTMLInputElement).value;
    this.updateRow(index, (row) => ({ ...row, part, chosen: true }));
  }

  protected pickOption(index: number, value: string): void {
    this.updateRow(index, (row) => ({ ...row, value, chosen: true }));
  }

  private updateRow(index: number, change: (row: LookupRow) => LookupRow): void {
    this.rows.update((rows) => rows.map((row, at) => (at === index ? change(row) : row)));
  }

  protected toggleGenre(index: number): void {
    this.genres.update((genres) =>
      genres.map((genre, at) => (at === index ? { ...genre, chosen: !genre.chosen } : genre)),
    );
  }

  protected toggleCover(): void {
    this.coverChosen.update((chosen) => !chosen);
  }

  protected markCoverBroken(): void {
    this.coverBroken.set(true);
  }

  protected shownValue(row: LookupRow, value: string): string {
    if (!value) {
      return '';
    }
    if (row.field === 'language') {
      return this.localFormatService.languageName(value);
    }
    if (row.field === 'binding') {
      return this.translocoService.translate(`books.binding.${value}`);
    }
    return value;
  }

  protected apply(): void {
    if (!this.count() || this.applying()) {
      return;
    }
    if (this.coverChosen() && this.showsCover()) {
      this.applying.set(true);
      this.bookApiService.lookupCover(this.isbn()).subscribe({
        next: (file) => this.finish({ kind: 'chosen', file, url: URL.createObjectURL(file) }),
        error: () => {
          this.applying.set(false);
          this.problem.set('books.lookup.coverFailed');
        },
      });
      return;
    }
    this.finish(null);
  }

  private finish(photo: { kind: 'chosen'; file: Blob; url: string } | null): void {
    const draft = appliedLookup(
      this.draft(),
      { rows: this.rows(), genres: this.genres(), photo },
      (name) => this.bookSeriesService.named(name)?.id ?? '',
    );
    this.applying.set(false);
    this.applied.emit(draft);
  }

  protected close(event?: Event): void {
    event?.preventDefault();
    event?.stopPropagation();
    this.closed.emit();
  }

  protected onScrimClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('lookup-scrim')) {
      this.close(event);
    }
  }
}
