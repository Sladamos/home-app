import { ChangeDetectionStrategy, Component, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { BookApiService } from '../data/book-api.service';
import { BookSummary, SeriesStack } from '../data/book-models';
import { BookCover } from '../shared/book-cover';
import { firstAuthorText, titleWithVolume } from '../shared/book-labels';

@Component({
  selector: 'app-series-stack-card',
  imports: [BookCover, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <button type="button" class="card" data-testid="series-stack" (click)="opened.emit()">
        <span class="stack" [attr.data-covers]="stack().firstBooks?.length ?? 0">
          @for (book of coversOf(stack()); track book.id) {
            <span class="stack-cover">
              <app-book-cover
                [title]="titleWithVolume(book.title, book.details?.edition?.volumeNumber)"
                [author]="firstAuthorText(book.authors, t)"
                [color]="book.details?.coverColor"
                [photoUrl]="photoUrlOf(book)"
              />
            </span>
          }
        </span>
        <span class="meta">
          <span class="title">{{ stack().name }}</span>
          <span class="authors">{{ firstAuthorText(firstBookOf(stack())?.authors, t) }}</span>
          <span class="series-tag" data-testid="series-stack-count">{{
            t('books.series.stack', {
              books: stack().books,
              finished: stack().finishedBooks,
            })
          }}</span>
        </span>
      </button>
    </ng-container>
  `,
  styles: `
    :host {
      display: contents;
    }
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class SeriesStackCard {
  protected readonly titleWithVolume = titleWithVolume;
  protected readonly firstAuthorText = firstAuthorText;

  private readonly bookApiService = inject(BookApiService);

  readonly stack = input.required<SeriesStack>();
  readonly opened = output();

  protected coversOf(stack: SeriesStack): BookSummary[] {
    return [...(stack.firstBooks ?? [])].reverse();
  }

  protected firstBookOf(stack: SeriesStack): BookSummary | undefined {
    return stack.firstBooks?.[0];
  }

  protected photoUrlOf(book: BookSummary): string | null {
    return book.coverId ? this.bookApiService.coverThumbnailUrl(book.coverId) : null;
  }
}
