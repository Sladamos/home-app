import { BookDraft, NO_SERIES, emptyDraft } from '../dialog/book-draft';
import { BookSummary } from '../data/book-models';
import { partsOf } from './series-order';

export interface SeriesToContinue {
  readonly id: string;
  readonly name: string;
  readonly mainGenres: readonly string[];
}

export function nextPartDraft(
  books: readonly BookSummary[],
  series: SeriesToContinue,
  color: string,
): BookDraft {
  const parts = partsOf(books);
  const lastPart = parts.at(-1);
  const source = lastPart?.books[0] ?? books.at(-1);
  const edition = source?.details?.edition;
  const genres = source?.details?.genres?.length ? source.details.genres : series.mainGenres;
  return {
    ...emptyDraft(color),
    authorship: source?.authors?.authorship ?? 'NAMED',
    authors: (source?.authors?.names ?? []).join(', '),
    genres: genres.join(', '),
    publisher: edition?.publisher ?? '',
    binding: edition?.binding ?? null,
    language: edition?.language ?? '',
    series: {
      ...NO_SERIES,
      id: series.id,
      name: series.name,
      part: String((lastPart?.part ?? 0) + 1),
    },
  };
}
