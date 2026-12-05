import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { TranslocoDirective } from '@jsverse/transloco';
import { AppIcon } from '../../shared/app-icon';
import { BookApiService } from '../data/book-api.service';
import { CoverPaste } from './cover-paste';
import { CoverTile, IsbnCoverTiles } from './isbn-cover-tiles';

type IsbnSearchState = 'idle' | 'searching' | 'done' | 'failed';

@Component({
  selector: 'app-cover-photo-panel',
  imports: [A11yModule, AppIcon, CoverPaste, TranslocoDirective],
  templateUrl: './cover-photo-panel.html',
  providers: [IsbnCoverTiles],
  host: { '(click)': 'onScrimClick($event)' },
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CoverPhotoPanel {
  readonly searchWords = input.required<readonly (string | undefined)[]>();
  readonly isbn = input('');
  readonly phoneAvailable = input(false);
  readonly picked = output<Blob>();
  readonly phoneChosen = output();
  readonly closed = output();

  private readonly bookApiService = inject(BookApiService);
  private readonly isbnCoverTiles = inject(IsbnCoverTiles);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly isbnSearch = signal<IsbnSearchState>('idle');
  protected readonly foundCovers = this.isbnCoverTiles.shown;
  protected readonly coversLoading = computed(
    () => this.isbnSearch() === 'searching' || this.isbnCoverTiles.loading(),
  );
  protected readonly nothingFound = computed(
    () => this.isbnSearch() === 'done' && !this.coversLoading() && this.foundCovers().length === 0,
  );

  protected searchByIsbn(): void {
    const isbn = this.isbn().trim();
    this.isbnSearch.set('searching');
    this.bookApiService
      .lookUpIsbn(isbn)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (lookup) => {
          this.isbnCoverTiles.show(isbn, lookup.proposal?.covers ?? []);
          this.isbnSearch.set('done');
        },
        error: () => this.isbnSearch.set('failed'),
      });
  }

  protected pickFound(tile: CoverTile): void {
    this.isbnCoverTiles
      .fileOf(tile)
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe({
        next: (file) => this.picked.emit(file),
        error: () => this.isbnCoverTiles.hide(tile.key),
      });
  }

  protected hideFound(key: string): void {
    this.isbnCoverTiles.hide(key);
  }

  protected chooseFile(event: Event): void {
    const file = (event.target as HTMLInputElement).files?.[0];
    if (file) {
      this.picked.emit(file);
    }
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
