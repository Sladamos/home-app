import { PublisherView } from '../data/book-models';
import { genreKeyOf, lookalikeOf } from '../genres/genre-match';

export function similarPublisherOf(
  publisher: PublisherView,
  all: readonly PublisherView[],
): PublisherView | undefined {
  const name = publisher.name ?? '';
  const others = all.filter((other) => other.name !== name);
  const key = genreKeyOf(name);
  const sameKey = others.find((other) => genreKeyOf(other.name ?? '') === key);
  const lookalike = lookalikeOf(name, others);
  const similar = sameKey ?? others.find((other) => other.name === lookalike?.genre);
  return similar && isMoreUsed(similar, publisher) ? similar : undefined;
}

function isMoreUsed(candidate: PublisherView, publisher: PublisherView): boolean {
  const candidateBooks = candidate.books ?? 0;
  const publisherBooks = publisher.books ?? 0;
  if (candidateBooks !== publisherBooks) {
    return candidateBooks > publisherBooks;
  }
  return (candidate.name ?? '').localeCompare(publisher.name ?? '', 'pl') < 0;
}
