import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { TranslocoDirective, TranslocoService } from '@jsverse/transloco';
import { LanguageService, LocalFormatService } from '@home-app/shell';
import { MissingData } from '../data/book-models';
import { ShelfService } from '../shelf/shelf.service';
import { BookWalkService } from '../walk/book-walk.service';
import { MissingDataService } from './missing-data.service';

@Component({
  selector: 'app-complete-data-page',
  imports: [TranslocoDirective],
  templateUrl: './complete-data-page.html',
  styles: `
    .missing-grid {
      display: grid;
      grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
      gap: 14px;
      margin: 8px 0 24px;
    }
    .missing-tile {
      display: flex;
      flex-direction: column;
      align-items: flex-start;
      gap: 10px;
      padding: 18px 20px;
      border: 1px solid var(--line);
      border-radius: 18px;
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
    .tile-name {
      font-weight: 600;
      font-size: 1rem;
    }
    .tile-count {
      color: var(--muted);
      font-size: 0.9rem;
    }
    .tile-count b {
      font-family: var(--display);
      font-size: 2rem;
      font-weight: 600;
      color: var(--text);
      margin-right: 4px;
    }
    .missing-tile.chosen .tile-count b {
      color: var(--accent-strong);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CompleteDataPage {
  private readonly shelfService = inject(ShelfService);
  private readonly missingDataService = inject(MissingDataService);
  private readonly bookWalkService = inject(BookWalkService);
  private readonly router = inject(Router);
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
