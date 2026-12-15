import { BookSummary, SeriesSlot } from '../data/book-models';
import {
  movedPart,
  partsOf,
  placeOf,
  reorderedBooks,
  reorderedUnnumbered,
  samePlaceGroup,
  unnumberedOf,
} from './series-order';

function book(id: string, slot: SeriesSlot, part?: number, order?: number): BookSummary {
  return { id, title: id, details: { series: { id: 's1', name: 'Wiedźmin', slot, part, order } } };
}

describe('series order', () => {
  it('groups the volumes of each part and leaves the extras out', () => {
    const parts = partsOf([
      book('krew-2', 'PART', 3),
      book('ostatnie', 'PART', 1),
      book('dodatek', 'EXTRA_AFTER_PART', 1),
      book('krew-1', 'PART', 3),
      book('koniec', 'EXTRA_AT_END'),
      { id: 'lalka', title: 'Lalka' },
    ]);

    expect(parts.map((part) => part.part)).toEqual([1, 3]);
    expect(parts[1].books.map((part) => part.id)).toEqual(['krew-2', 'krew-1']);
  });

  it('moves a part to its new place', () => {
    const parts = partsOf([book('a', 'PART', 1), book('b', 'PART', 2), book('c', 'PART', 3)]);

    expect(movedPart(parts, 2, 0).map((part) => part.part)).toEqual([3, 1, 2]);
    expect(movedPart(parts, 0, 1).map((part) => part.part)).toEqual([2, 1, 3]);
  });

  it('renumbers parts together with their extras and keeps the reading order', () => {
    const books = [
      book('przed', 'EXTRA_BEFORE_FIRST'),
      book('a', 'PART', 1),
      book('po-a', 'EXTRA_AFTER_PART', 1),
      book('b', 'PART', 2),
      book('koniec', 'EXTRA_AT_END'),
    ];

    const reordered = reorderedBooks(books, movedPart(partsOf(books), 1, 0));

    expect(reordered.map((moved) => moved.id)).toEqual(['przed', 'b', 'a', 'po-a', 'koniec']);
    expect(reordered.map((moved) => moved.details?.series?.part)).toEqual([
      undefined,
      1,
      2,
      2,
      undefined,
    ]);
  });

  it('lists the unnumbered books and places them after the parts', () => {
    const books = [
      book('a', 'PART', 1),
      book('koniec', 'EXTRA_AT_END'),
      book('arthas', 'UNNUMBERED', undefined, 1),
      book('illidan', 'UNNUMBERED', undefined, 2),
    ];
    const parts = partsOf(books);
    const unnumbered = unnumberedOf(books);

    expect(unnumbered.map((found) => found.id)).toEqual(['arthas', 'illidan']);
    expect(books.map((found) => placeOf(parts, unnumbered, found))).toEqual([0, -1, 1, 2]);
    expect(samePlaceGroup(parts.length, 1, 2)).toBe(true);
    expect(samePlaceGroup(parts.length, 0, 1)).toBe(false);
  });

  it('keeps the unnumbered books in their new order without numbers', () => {
    const books = [
      book('a', 'PART', 1),
      book('serce', 'UNNUMBERED'),
      book('arthas', 'UNNUMBERED', undefined, 1),
      book('illidan', 'UNNUMBERED', undefined, 2),
    ];
    const unnumbered = unnumberedOf(books);
    const newOrder = [unnumbered[2], unnumbered[0], unnumbered[1]];

    const reordered = reorderedUnnumbered(books, newOrder);

    expect(reordered.map((moved) => moved.id)).toEqual(['a', 'illidan', 'serce', 'arthas']);
    expect(reordered.map((moved) => moved.details?.series?.order)).toEqual([undefined, 1, 2, 3]);
    expect(reordered.map((moved) => moved.details?.series?.part)).toEqual([
      1,
      undefined,
      undefined,
      undefined,
    ]);
  });

  it('puts unnumbered books without an order after the ordered ones', () => {
    const books = [book('bez', 'UNNUMBERED'), book('drugi', 'UNNUMBERED', undefined, 2)];

    const reordered = reorderedBooks(books, partsOf(books));

    expect(reordered.map((moved) => moved.id)).toEqual(['drugi', 'bez']);
  });
});
