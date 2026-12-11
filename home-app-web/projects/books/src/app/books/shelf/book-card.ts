import { ChangeDetectionStrategy, Component, computed, inject, input, output } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { BookApiService } from '../data/book-api.service';
import { BookSummary } from '../data/book-models';
import { BookCover } from '../shared/book-cover';
import {
  authorsText,
  firstAuthorText,
  seriesPlaceText,
  titleWithVolume,
} from '../shared/book-labels';
import { BookStars } from '../shared/book-stars';

@Component({
  selector: 'app-book-card',
  imports: [BookCover, BookStars, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <button type="button" class="card" data-testid="book-card" (click)="opened.emit()">
        <app-book-cover
          [title]="book().title ?? ''"
          [volume]="book().details?.edition?.volumeNumber"
          [author]="firstAuthorText(book().authors, t)"
          [color]="book().details?.coverColor"
          [photoUrl]="photoUrl()"
        />
        <span class="meta">
          <span class="title">{{ title() }}</span>
          <span class="authors">{{ authorsText(book().authors, t) }}</span>
          @if (seriesPlaceText(book().details, t); as placement) {
            <span class="series-tag" data-testid="card-series">{{ placement }}</span>
          }
          <span class="row">
            <span class="status" [class]="'s-' + copyStatus()">
              <span class="dot"></span>
              @if (book().copy?.person) {
                {{ t('books.card.' + copyStatus(), { person: book().copy?.person }) }}
              } @else {
                {{ t('books.copy.status.' + copyStatus()) }}
              }
            </span>
            <app-book-stars
              [rating]="book().details?.rating"
              [favorite]="!!book().details?.favorite"
            />
          </span>
          @if (book().reading?.status === 'READING') {
            <span class="row"
              ><span class="reading-tag">{{ t('books.reading.status.READING') }}</span></span
            >
          }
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
export class BookCard {
  protected readonly authorsText = authorsText;
  protected readonly firstAuthorText = firstAuthorText;
  protected readonly seriesPlaceText = seriesPlaceText;
  protected readonly title = computed(() =>
    titleWithVolume(this.book().title, this.book().details?.edition?.volumeNumber),
  );

  private readonly bookApiService = inject(BookApiService);

  readonly book = input.required<BookSummary>();
  readonly opened = output();

  protected readonly copyStatus = computed(() => this.book().copy?.status ?? 'ON_SHELF');
  protected readonly photoUrl = computed(() => {
    const coverId = this.book().coverId;
    return coverId ? this.bookApiService.coverThumbnailUrl(coverId) : null;
  });
}
