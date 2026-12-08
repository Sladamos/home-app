import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { LanguageService, LocalFormatService } from '@home-app/shell';
import { BookApiService } from '../data/book-api.service';
import { IncompleteBook, MissingData } from '../data/book-models';
import { BookCover } from '../shared/book-cover';
import { ShelfService } from '../shelf/shelf.service';
import { BookWalkService } from '../walk/book-walk.service';
import { MissingDataService } from './missing-data.service';

@Component({
  selector: 'app-complete-data-page',
  imports: [TranslocoDirective, BookCover],
  templateUrl: './complete-data-page.html',
  styles: `
    :host {
      display: block;
      container-type: inline-size;
    }
    .complete {
      max-width: 1480px;
      margin: 0 auto;
    }
    .missing-grid {
      display: grid;
      grid-template-columns: 1fr;
      gap: 18px;
      margin: 8px 0 28px;
    }
    @container (min-width: 600px) {
      .missing-grid {
        grid-template-columns: repeat(2, 1fr);
      }
    }
    @container (min-width: 940px) {
      .missing-grid {
        grid-template-columns: repeat(3, 1fr);
      }
    }
    @container (min-width: 1300px) {
      .missing-grid {
        grid-template-columns: repeat(4, 1fr);
      }
    }
    .missing-tile {
      display: flex;
      flex-direction: column;
      gap: 18px;
      padding: 22px 24px 24px;
      border: 1px solid var(--line);
      border-radius: 22px;
      background: var(--surface);
      color: var(--text);
      text-align: left;
      transition:
        border-color 0.15s,
        background 0.15s,
        box-shadow 0.15s;
    }
    .missing-tile:hover:not(:disabled) {
      border-color: var(--accent);
      box-shadow: var(--shadow);
    }
    .missing-tile.chosen:not(:disabled) {
      border-color: var(--accent-strong);
      background: var(--surface-2);
      box-shadow: 0 0 0 2px var(--accent-strong) inset;
    }
    .missing-tile:disabled {
      opacity: 0.45;
      cursor: default;
    }
    .tile-head {
      display: flex;
      align-items: baseline;
      justify-content: space-between;
      gap: 12px;
    }
    .tile-name {
      font-weight: 600;
      font-size: 1.1rem;
    }
    .tile-count {
      color: var(--muted);
      font-size: 0.9rem;
      white-space: nowrap;
    }
    .tile-count b {
      font-family: var(--display);
      font-size: 2.2rem;
      font-weight: 600;
      color: var(--text);
      margin-right: 4px;
    }
    .missing-tile.chosen .tile-count b {
      color: var(--accent-strong);
    }
    .tile-samples {
      display: grid;
      grid-template-columns: repeat(4, 1fr);
      gap: 10px;
    }
    .tile-sample {
      display: block;
      min-width: 0;
    }
    .complete-actions {
      display: flex;
      justify-content: center;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CompleteDataPage {
  private readonly shelfService = inject(ShelfService);
  private readonly missingDataService = inject(MissingDataService);
  private readonly bookWalkService = inject(BookWalkService);
  private readonly router = inject(Router);
  private readonly bookApiService = inject(BookApiService);
  private readonly languageService = inject(LanguageService);
  private readonly translocoService = inject(TranslocoService);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly chosen = signal<readonly MissingData[]>([]);
  protected readonly counts = computed(() => {
    const counts = this.missingDataService.countsOf(this.shelfService.incompleteBooks());
    return this.missingDataService.byName(counts, {
      language: this.languageService.current(),
      nameOf: (data) => this.nameOf(data),
    });
  });
  protected readonly booksToReview = computed(() =>
    this.missingDataService.booksMissing(this.shelfService.incompleteBooks(), this.chosen()),
  );

  protected nameOf(data: MissingData): string {
    return this.translocoService.translate(`books.complete.data.${data}`);
  }

  protected thumbnailOf(book: IncompleteBook): string | null {
    const coverId = book.cover?.coverId;
    return coverId ? this.bookApiService.coverThumbnailUrl(coverId) : null;
  }

  protected isChosen(data: MissingData): boolean {
    return this.chosen().includes(data);
  }

  protected toggle(data: MissingData): void {
    this.chosen.update((chosen) =>
      chosen.includes(data) ? chosen.filter((each) => each !== data) : [...chosen, data],
    );
  }

  protected start(): void {
    const books = this.booksToReview();
    void this.router
      .navigateByUrl('/')
      .then(() => this.bookWalkService.start({ kind: 'missingData' }, books));
  }
}
