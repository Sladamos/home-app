import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  output,
  signal,
} from '@angular/core';
import { A11yModule } from '@angular/cdk/a11y';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable, forkJoin, map, of, switchMap } from 'rxjs';
import { ToastService } from '../../core/toast/toast.service';
import { AppIcon } from '../../shared/app-icon';
import { BookApiService } from '../data/book-api.service';
import { BookShelfPage, BookSummary, ShelfEntry } from '../data/book-models';
import { messageKeyOf } from '../data/problem-message';
import { BookDialogService } from '../dialog/book-dialog.service';
import { BookCover } from '../shared/book-cover';
import { BookLoader } from '../shared/book-loader';
import { authorsText, titleWithVolume } from '../shared/book-labels';
import { ShelfService } from './shelf.service';

interface Drawn {
  readonly book: BookSummary;
  readonly seriesName: string | null;
}

@Component({
  selector: 'app-random-book',
  imports: [A11yModule, AppIcon, BookCover, BookLoader, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="scrim">
        <div
          class="random"
          role="dialog"
          aria-modal="true"
          aria-labelledby="random-book-title"
          data-testid="random-book"
          cdkTrapFocus
          [cdkTrapFocusAutoCapture]="true"
        >
          <header>
            <h3 id="random-book-title">{{ t('books.random.title') }}</h3>
            <button
              type="button"
              class="btn text"
              data-testid="random-book-close"
              [attr.aria-label]="t('books.random.close')"
              (click)="closed.emit()"
            >
              <app-icon name="close" />
            </button>
          </header>
          @if (problem(); as error) {
            <p class="hint err-msg" role="alert">{{ t(error) }}</p>
          } @else if (drawn(); as current) {
            <div class="drawn">
              <span class="drawn-cover">
                <app-book-cover
                  [title]="
                    titleWithVolume(current.book.title, current.book.details?.edition?.volumeNumber)
                  "
                  [author]="authorsText(current.book.authors, t)"
                  [color]="current.book.details?.coverColor"
                  [photoUrl]="photoUrl()"
                />
              </span>
              <div class="drawn-text">
                <strong data-testid="random-book-title">{{
                  titleWithVolume(current.book.title, current.book.details?.edition?.volumeNumber)
                }}</strong>
                <span>{{ authorsText(current.book.authors, t) }}</span>
                @if (current.seriesName; as series) {
                  <small>{{ series }}</small>
                }
                @if (current.book.details?.edition?.pageCount; as pages) {
                  <small>{{ t('books.statistics.month.pages', { pages: pages }) }}</small>
                }
              </div>
            </div>
            <p class="hint">{{ t('books.random.hint') }}</p>
            <div class="actions">
              <button
                type="button"
                class="btn ghost"
                data-testid="random-book-again"
                [disabled]="busy() || entries().length < 2"
                (click)="draw()"
              >
                <app-icon name="dice" />{{ t('books.random.again') }}
              </button>
              <button
                type="button"
                class="btn ghost"
                data-testid="random-book-open"
                (click)="open(current.book)"
              >
                {{ t('books.random.open') }}
              </button>
              <button
                type="button"
                class="btn primary"
                data-testid="random-book-start"
                [disabled]="busy()"
                (click)="start(current.book)"
              >
                {{ t('books.random.start') }}
              </button>
            </div>
          } @else if (!busy()) {
            <p class="hint" data-testid="random-book-nothing">{{ t('books.random.nothing') }}</p>
          } @else {
            <app-book-loader [compact]="true" />
          }
        </div>
      </div>
    </ng-container>
  `,
  styles: `
    .scrim {
      position: fixed;
      inset: 0;
      z-index: 60;
      display: grid;
      place-items: center;
      padding: 24px;
      background: var(--scrim);
    }
    .random {
      width: min(520px, 100%);
      display: grid;
      gap: 16px;
      padding: 24px 26px;
      border-radius: var(--r-dialog);
      background: var(--surface);
      border: 1px solid var(--line);
      box-shadow: var(--shadow);
    }
    header {
      display: flex;
      align-items: center;
      justify-content: space-between;
    }
    h3 {
      margin: 0;
      font-family: var(--display);
      font-weight: 800;
    }
    .drawn {
      display: grid;
      grid-template-columns: 120px minmax(0, 1fr);
      gap: 18px;
      align-items: center;
    }
    .drawn-cover {
      display: block;
      width: 120px;
    }
    .drawn-text {
      display: grid;
      gap: 4px;
    }
    .drawn-text strong {
      font-family: var(--display);
      font-size: 1.2rem;
    }
    .drawn-text small {
      color: var(--muted);
    }
    .hint {
      margin: 0;
    }
    .actions {
      display: flex;
      flex-wrap: wrap;
      justify-content: flex-end;
      gap: 8px;
    }
  `,
  host: { '(click)': 'onScrimClick($event)', '(document:keydown.escape)': 'onEscape($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class RandomBook implements OnInit {
  protected readonly titleWithVolume = titleWithVolume;
  readonly closed = output<void>();

  protected readonly authorsText = authorsText;
  private readonly bookApiService = inject(BookApiService);
  private readonly bookDialogService = inject(BookDialogService);
  private readonly shelfService = inject(ShelfService);
  private readonly toastService = inject(ToastService);

  protected readonly entries = signal<ShelfEntry[]>([]);
  protected readonly drawn = signal<Drawn | null>(null);
  protected readonly busy = signal(true);
  protected readonly problem = signal<string | null>(null);
  private lastIndex = -1;

  protected readonly photoUrl = computed(() => {
    const coverId = this.drawn()?.book.coverId;
    return coverId ? this.bookApiService.fullCoverUrl(coverId) : null;
  });

  ngOnInit(): void {
    this.allEntries().subscribe({
      next: (entries) => {
        this.entries.set(entries);
        this.draw();
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  protected onScrimClick(event: MouseEvent): void {
    if ((event.target as HTMLElement).classList.contains('scrim')) {
      this.closed.emit();
    }
  }

  protected onEscape(event: Event): void {
    if (event.defaultPrevented) {
      return;
    }
    event.preventDefault();
    this.closed.emit();
  }

  protected draw(): void {
    const entries = this.entries();
    if (!entries.length) {
      this.busy.set(false);
      return;
    }
    const index = this.randomIndex(entries.length);
    this.lastIndex = index;
    const entry = entries[index];
    this.busy.set(true);
    this.resolve(entry).subscribe({
      next: (drawn) => {
        this.drawn.set(drawn);
        this.busy.set(false);
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  protected open(book: BookSummary): void {
    this.closed.emit();
    this.bookDialogService.openBook(book.id ?? '');
  }

  protected start(book: BookSummary): void {
    this.busy.set(true);
    this.bookApiService.patchBook(book.id ?? '', { reading: { status: 'READING' } }).subscribe({
      next: () => {
        this.toastService.show({
          messageKey: 'books.random.started',
          params: { title: book.title ?? '' },
        });
        this.shelfService.refresh();
        this.closed.emit();
      },
      error: (error: unknown) => this.fail(error),
    });
  }

  private resolve(entry: ShelfEntry): Observable<Drawn | null> {
    if (entry.book) {
      return of({ book: entry.book, seriesName: null });
    }
    const series = entry.series;
    return this.bookApiService.unreadOnShelf(0, series?.id ?? null).pipe(
      map((page) => {
        const next = (page.entries ?? []).find((seriesEntry) => seriesEntry.book)?.book;
        return next ? { book: next, seriesName: series?.name ?? null } : null;
      }),
    );
  }

  private allEntries(): Observable<ShelfEntry[]> {
    return this.bookApiService.unreadOnShelf(0, null).pipe(
      switchMap((first) => {
        const more = Array.from({ length: Math.max(0, (first.totalPages ?? 1) - 1) }, (_, index) =>
          this.bookApiService.unreadOnShelf(index + 1, null),
        );
        return more.length
          ? forkJoin(more).pipe(map((pages) => [first, ...pages]))
          : of([first] as BookShelfPage[]);
      }),
      map((pages) => pages.flatMap((page) => page.entries ?? [])),
    );
  }

  private randomIndex(count: number): number {
    if (count === 1) {
      return 0;
    }
    const index = Math.floor(Math.random() * (count - 1));
    return index >= this.lastIndex && this.lastIndex >= 0 ? index + 1 : index;
  }

  private fail(error: unknown): void {
    this.busy.set(false);
    this.problem.set(messageKeyOf(error));
  }
}
