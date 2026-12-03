import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  ElementRef,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
  viewChild,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { catchError, from, mergeMap, of, switchMap } from 'rxjs';
import { LocalFormatService } from '../../core/i18n/local-format.service';
import { AppIcon } from '../../shared/app-icon';
import { BookApiService } from '../data/book-api.service';
import { BookLookup } from '../data/book-models';
import { BookDraft } from '../dialog/book-draft';
import { BookGenreService } from '../genres/book-genre.service';
import { BookSeriesService } from '../series/book-series.service';
import { CoverFingerprint, CoverPicture, looksTheSame, pictureOf } from './cover-fingerprint';
import {
  GenreChoice,
  LookupRow,
  appliedLookup,
  chosenCount,
  genreChoicesOf,
  lookupRowsOf,
} from './lookup-proposal';

type LookupState = 'loading' | 'ready' | 'failed';

type CoverState = 'loading' | 'ready' | 'hidden';

interface CoverTile {
  key: string;
  otherEdition: boolean;
  state: CoverState;
  file: Blob | null;
  url: string | null;
}

interface LoadedCover {
  key: string;
  file: Blob;
  picture: CoverPicture | null;
}

type PasteState = 'idle' | 'loading' | 'failed';

const COVERS_AT_ONCE = 2;
const PASTED = 'pasted';
const WEB_LINK = /^https?:\/\/\S+$/i;
const PICTURE_DATA = /^data:image\/[a-z+.-]+;base64,/i;
const IMAGE_SEARCH = 'https://www.google.com/search?tbm=isch&q=';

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
  private readonly destroyRef = inject(DestroyRef);
  private readonly coverFingerprints = new Map<string, CoverFingerprint>();
  private readonly pasteField = viewChild<ElementRef<HTMLInputElement>>('pasteField');

  protected readonly state = signal<LookupState>('loading');
  protected readonly lookup = signal<BookLookup | null>(null);
  protected readonly rows = signal<LookupRow[]>([]);
  protected readonly genres = signal<GenreChoice[]>([]);
  protected readonly covers = signal<CoverTile[]>([]);
  protected readonly chosenCover = signal<string | null>(null);
  protected readonly coverWanted = signal(false);
  protected readonly applying = signal(false);
  protected readonly problem = signal<string | null>(null);
  protected readonly pasteState = signal<PasteState>('idle');
  protected readonly coverSearchUrl = computed(() => {
    const draft = this.draft();
    const proposal = this.lookup()?.proposal ?? {};
    const words = [
      draft.title.trim() || proposal.titles?.[0],
      draft.authors.trim() || proposal.authors?.[0],
      draft.publisher.trim() || proposal.publishers?.[0],
      draft.series.name.trim() || proposal.series?.name,
      this.translocoService.translate('books.lookup.coverWord'),
    ];
    const query = words.filter((word) => word && word.trim()).join(' ');
    return IMAGE_SEARCH + encodeURIComponent(query);
  });
  protected readonly isbn = computed(() => this.draft().isbn.trim());
  protected readonly shownCovers = computed(() =>
    this.covers().filter((cover) => cover.state === 'ready'),
  );
  protected readonly coversLoading = computed(() =>
    this.covers().some((cover) => cover.state === 'loading'),
  );
  protected readonly coverToApply = computed(() => {
    const chosen = this.chosenCover();
    const tile = this.shownCovers().find((cover) => cover.key === chosen);
    return this.coverWanted() && tile ? tile : null;
  });
  protected readonly found = computed(
    () => this.lookup()?.sources?.some((source) => source.status === 'FOUND') ?? false,
  );
  protected readonly offersSomething = computed(
    () => this.rows().length > 0 || this.genres().length > 0 || this.showsCover(),
  );
  protected readonly showsCover = computed(() => this.shownCovers().length > 0);
  protected readonly count = computed(() =>
    chosenCount({ rows: this.rows(), genres: this.genres() }, this.coverToApply() !== null),
  );

  constructor() {
    this.destroyRef.onDestroy(() =>
      this.covers().forEach((cover) => cover.url && URL.revokeObjectURL(cover.url)),
    );
  }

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
    const covers: CoverTile[] = (proposal.covers ?? []).map((cover) => ({
      key: cover.key ?? '',
      otherEdition: cover.otherEdition ?? false,
      state: 'loading',
      file: null,
      url: null,
    }));
    this.covers.set(covers);
    this.chosenCover.set(covers[0]?.key ?? null);
    this.coverWanted.set(
      draft.photo.kind === 'none' && covers.some((cover) => !cover.otherEdition),
    );
    this.state.set('ready');
    this.loadCovers(covers.map((cover) => cover.key));
  }

  private loadCovers(keys: string[]): void {
    from(keys)
      .pipe(
        mergeMap((key) => this.loadedCover(key), COVERS_AT_ONCE),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((loaded) => this.showCover(loaded));
  }

  private loadedCover(key: string) {
    return this.bookApiService.lookupCover(this.isbn(), key).pipe(
      switchMap(async (file) => ({ key, file, picture: await pictureOf(file) })),
      catchError(() => of({ key, file: null, picture: null })),
    );
  }

  private sameCoverAs(fingerprint: CoverFingerprint | null): CoverTile | undefined {
    if (!fingerprint) {
      return undefined;
    }
    return this.covers().find((cover) => {
      const shown = this.coverFingerprints.get(cover.key);
      return cover.state === 'ready' && shown !== undefined && looksTheSame(shown, fingerprint);
    });
  }

  private showCover(loaded: LoadedCover | { key: string; file: null }): void {
    if (!loaded.file) {
      this.markCover(loaded.key, 'hidden');
      return;
    }
    const tile = this.covers().find((cover) => cover.key === loaded.key);
    const fingerprint = loaded.picture?.fingerprint ?? null;
    if (tile?.otherEdition && loaded.picture?.coverShaped === false) {
      this.markCover(loaded.key, 'hidden');
      return;
    }
    const same = this.sameCoverAs(fingerprint);
    if (same && (tile?.otherEdition || !same.otherEdition)) {
      this.markCover(loaded.key, 'hidden');
      return;
    }
    if (same) {
      this.markCover(same.key, 'hidden');
    }
    if (fingerprint) {
      this.coverFingerprints.set(loaded.key, fingerprint);
    }
    const { key, file } = loaded;
    const url = URL.createObjectURL(file);
    this.covers.update((covers) =>
      covers.map((cover) => (cover.key === key ? { ...cover, state: 'ready', file, url } : cover)),
    );
    if (this.chosenCover() === null) {
      this.chosenCover.set(key);
    }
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

  protected pasteCover(event: ClipboardEvent): void {
    const picture = Array.from(event.clipboardData?.files ?? []).find((file) =>
      file.type.startsWith('image/'),
    );
    if (picture) {
      event.preventDefault();
      this.usePastedPicture(picture);
      return;
    }
    const text = event.clipboardData?.getData('text/plain').trim() ?? '';
    if (WEB_LINK.test(text) || PICTURE_DATA.test(text)) {
      event.preventDefault();
      this.useLink(text);
    }
  }

  protected dropCover(event: DragEvent): void {
    event.preventDefault();
    const picture = Array.from(event.dataTransfer?.files ?? []).find((file) =>
      file.type.startsWith('image/'),
    );
    if (picture) {
      this.usePastedPicture(picture);
      return;
    }
    const link = event.dataTransfer?.getData('text/uri-list').split(/\r?\n/)[0]?.trim() ?? '';
    if (link) {
      this.useLink(link);
    }
  }

  protected submitLink(event: Event): void {
    event.preventDefault();
    const field = event.target as HTMLInputElement;
    this.useLink(field.value.trim());
  }

  private useLink(link: string): void {
    if (PICTURE_DATA.test(link)) {
      fetch(link)
        .then((answer) => answer.blob())
        .then((picture) => this.usePastedPicture(picture))
        .catch(() => this.pasteState.set('failed'));
      return;
    }
    if (!WEB_LINK.test(link)) {
      this.pasteState.set('failed');
      return;
    }
    this.pasteState.set('loading');
    this.bookApiService
      .linkedCover(link)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (picture) => this.usePastedPicture(picture),
        error: () => this.pasteState.set('failed'),
      });
  }

  private usePastedPicture(picture: Blob): void {
    const url = URL.createObjectURL(picture);
    const pasted: CoverTile = {
      key: PASTED,
      otherEdition: false,
      state: 'ready',
      file: picture,
      url,
    };
    this.covers.update((covers) => {
      covers
        .filter((cover) => cover.key === PASTED && cover.url)
        .forEach((cover) => URL.revokeObjectURL(cover.url ?? ''));
      return [pasted, ...covers.filter((cover) => cover.key !== PASTED)];
    });
    this.chosenCover.set(PASTED);
    this.coverWanted.set(true);
    this.pasteState.set('idle');
    const field = this.pasteField();
    if (field) {
      field.nativeElement.value = '';
    }
  }

  protected isPasted(cover: CoverTile): boolean {
    return cover.key === PASTED;
  }

  protected toggleCover(): void {
    this.coverWanted.update((wanted) => !wanted);
  }

  protected pickCover(key: string): void {
    this.chosenCover.set(key);
    this.coverWanted.set(true);
  }

  protected markCover(key: string, state: CoverState): void {
    this.covers.update((covers) =>
      covers.map((cover) => (cover.key === key ? { ...cover, state } : cover)),
    );
    if (state === 'hidden' && this.chosenCover() === key) {
      this.chosenCover.set(this.shownCovers()[0]?.key ?? null);
    }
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
    const cover = this.coverToApply();
    if (cover?.file) {
      this.finish({ kind: 'chosen', file: cover.file, url: URL.createObjectURL(cover.file) });
      return;
    }
    if (cover) {
      this.applying.set(true);
      this.problem.set(null);
      this.bookApiService.lookupCover(this.isbn(), cover.key).subscribe({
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
