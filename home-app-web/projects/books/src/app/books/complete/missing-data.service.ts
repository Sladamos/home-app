import { Injectable } from '@angular/core';
import { IncompleteBook, MISSING_DATA, MissingData } from '../data/book-models';
import { BookWalkBook } from '../walk/book-walk.service';

export interface MissingDataCount {
  readonly data: MissingData;
  readonly books: number;
  readonly samples: readonly IncompleteBook[];
}

const SAMPLES = 4;

export interface MissingDataNames {
  readonly language: string;
  nameOf(data: MissingData): string;
}

@Injectable({ providedIn: 'root' })
export class MissingDataService {
  countsOf(books: readonly IncompleteBook[]): readonly MissingDataCount[] {
    return MISSING_DATA.map((data) => {
      const missing = books.filter((book) => book.missing?.includes(data));
      return { data, books: missing.length, samples: missing.slice(0, SAMPLES) };
    }).filter((count) => count.books > 0);
  }

  byName(
    counts: readonly MissingDataCount[],
    dataNames: MissingDataNames,
  ): readonly MissingDataCount[] {
    const collator = new Intl.Collator(dataNames.language);
    return [...counts].sort((first, second) =>
      collator.compare(dataNames.nameOf(first.data), dataNames.nameOf(second.data)),
    );
  }

  booksMissing(
    books: readonly IncompleteBook[],
    chosen: readonly MissingData[],
  ): readonly BookWalkBook[] {
    return books
      .map((book) => ({
        id: book.id ?? '',
        title: book.title ?? '',
        missing: (book.missing ?? []).filter((data) => chosen.includes(data)),
      }))
      .filter((book) => book.missing.length > 0);
  }
}
