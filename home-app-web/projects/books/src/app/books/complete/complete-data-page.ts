import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { LocalFormatService } from '@home-app/shell';
import { MissingData } from '../data/book-models';
import { ShelfService } from '../shelf/shelf.service';
import { BookWalkService } from '../walk/book-walk.service';
import { MissingDataService } from './missing-data.service';

@Component({
  selector: 'app-complete-data-page',
  imports: [TranslocoDirective],
  templateUrl: './complete-data-page.html',
  styles: `
    .missing-list {
      display: flex;
      flex-direction: column;
      gap: 4px;
      max-width: 520px;
      margin: 8px 0 20px;
    }
    .missing-row {
      display: flex;
      align-items: center;
      gap: 12px;
      padding: 10px 14px;
      border-radius: 12px;
      cursor: pointer;
    }
    .missing-row:hover {
      background: var(--surface-2, rgba(127, 127, 127, 0.08));
    }
    .missing-row.none {
      opacity: 0.5;
      cursor: default;
    }
    .missing-row .name {
      flex: 1;
    }
    .missing-row .missing-books {
      font-weight: 600;
    }
    .missing-row:not(.none) .missing-books {
      color: var(--accent);
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CompleteDataPage {
  private readonly shelfService = inject(ShelfService);
  private readonly missingDataService = inject(MissingDataService);
  private readonly bookWalkService = inject(BookWalkService);
  private readonly router = inject(Router);
  protected readonly localFormatService = inject(LocalFormatService);

  protected readonly chosen = signal<readonly MissingData[]>([]);
  protected readonly counts = computed(() =>
    this.missingDataService.countsOf(this.shelfService.incompleteBooks()),
  );
  protected readonly booksToReview = computed(() =>
    this.missingDataService.booksMissing(this.shelfService.incompleteBooks(), this.chosen()),
  );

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
