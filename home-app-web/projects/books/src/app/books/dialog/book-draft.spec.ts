import { BookView } from '../data/book-models';
import {
  BookDraft,
  NO_SERIES,
  canAddNextVolume,
  changedParts,
  copyProblem,
  draftErrors,
  draftOf,
  emptyDraft,
  isbnValid,
  newBookErrors,
  nextPartDraft,
  nextVolumeDraft,
  patchRequestOf,
  putRequestOf,
  splitList,
} from './book-draft';

const coverUrl = (coverId: string) => `/covers/${coverId}`;

const lalka: BookView = {
  id: 'b1',
  title: 'Lalka',
  authors: { authorship: 'NAMED', names: ['Bolesław Prus'] },
  details: {
    genres: ['Powieść', 'Klasyka'],
    rating: 4,
    favorite: true,
    coverColor: '#b3262d',
    description: 'Warszawa',
    edition: {
      isbn: '9788373271890',
      publisher: 'Znak',
      publicationYear: 2014,
      publicationDate: '2014-09-10',
      binding: 'HARDCOVER',
      language: 'pl',
      pageCount: 680,
      filmCover: false,
    },
  },
  copy: { status: 'LENT_TO', person: 'Anna', since: '2026-11-20' },
  reading: { status: 'FINISHED', finishedOn: '2026-10-10' },
  coverId: 'c1',
};

function draftWith(change: Partial<BookDraft>): BookDraft {
  return { ...draftOf(lalka, coverUrl), ...change };
}

describe('book draft', () => {
  it('reads every part of a saved book', () => {
    const draft = draftOf(lalka, coverUrl);

    expect(draft).toEqual({
      copy: { status: 'LENT_TO', person: 'Anna', since: '2026-11-20' },
      reading: { status: 'FINISHED', finishedOn: '2026-10-10' },
      rating: 4,
      favorite: true,
      title: 'Lalka',
      authorship: 'NAMED',
      authors: 'Bolesław Prus',
      genres: 'Powieść, Klasyka',
      series: NO_SERIES,
      publisher: 'Znak',
      isbn: '9788373271890',
      pages: '680',
      publicationYear: '2014',
      publicationDate: '2014-09-10',
      binding: 'HARDCOVER',
      language: 'pl',
      filmCover: false,
      volumeNumber: '',
      volumeCount: '',
      description: 'Warszawa',
      color: '#b3262d',
      photo: { kind: 'saved', coverId: 'c1', url: '/covers/c1' },
    });
  });

  it('starts a new book on the shelf in the given colour', () => {
    const draft = emptyDraft('#1c4d2e');

    expect(draft.copy.status).toBe('ON_SHELF');
    expect(draft.reading.status).toBe('NOT_READ');
    expect(draft.authorship).toBe('NAMED');
    expect(draft.color).toBe('#1c4d2e');
    expect(draft.photo).toEqual({ kind: 'none' });
  });

  it('reads a book without named author and with only the year published', () => {
    const anthology: BookView = {
      title: 'Encyklopedia zdrowia',
      authors: { authorship: 'COLLECTIVE', names: [] },
      details: { edition: { publicationYear: 1974 } },
    };

    const draft = draftOf(anthology, coverUrl);

    expect(draft.authorship).toBe('COLLECTIVE');
    expect(draft.authors).toBe('');
    expect(draft.publicationYear).toBe('1974');
    expect(draft.publicationDate).toBe('');
    expect(draft.color).toBe('#6d28d9');
  });

  it('splits comma separated lists and drops blanks', () => {
    expect(splitList(' Lem ,  , Prus,')).toEqual(['Lem', 'Prus']);
  });

  it('lists only the parts that differ from the saved book', () => {
    const saved = draftOf(lalka, coverUrl);
    const draft = { ...saved, rating: 5, title: 'Lalka II', photo: { kind: 'none' as const } };

    expect(changedParts(saved, saved)).toEqual([]);
    expect(changedParts(draft, saved)).toEqual(['rating', 'title', 'photo']);
  });

  it('treats a newly chosen photo as a change', () => {
    const saved = draftOf(lalka, coverUrl);
    const chosen = { kind: 'chosen' as const, file: new Blob(), url: 'blob:1' };

    expect(changedParts({ ...saved, photo: chosen }, saved)).toEqual(['photo']);
  });

  it('accepts a complete draft', () => {
    expect(draftErrors(draftWith({}))).toEqual({});
  });

  it('names every field that is wrong with its message key', () => {
    const errors = draftErrors(
      draftWith({
        title: ' ',
        authors: ' , ',
        isbn: '978-83-7327-189-1',
        pages: '-3',
        publicationYear: '19x4',
        description: 'x'.repeat(301),
      }),
    );

    expect(errors).toEqual({
      title: 'book.validation.title',
      authors: 'book.authors.required',
      isbn: 'book.validation.isbn',
      pages: 'book.validation.pages',
      publicationYear: 'book.validation.publicationYear',
      description: 'book.validation.description',
    });
  });

  it('needs no names for unknown author or collective work', () => {
    expect(draftErrors(draftWith({ authorship: 'UNKNOWN', authors: '' }))).toEqual({});
    expect(draftErrors(draftWith({ authorship: 'COLLECTIVE', authors: '' }))).toEqual({});
  });

  it('wants the exact publication date in the year published', () => {
    expect(draftErrors(draftWith({ publicationYear: '2015' }))).toEqual({
      publicationYear: 'book.validation.publicationDate',
    });
    expect(draftErrors(draftWith({ publicationYear: '0' }))).toEqual({
      publicationYear: 'book.validation.publicationYear',
    });
    expect(draftErrors(draftWith({ publicationYear: '1974', publicationDate: '' }))).toEqual({});
  });

  it('checks ISBN-10 and ISBN-13 check digits', () => {
    expect(isbnValid('978-83-7327-189-0')).toBe(true);
    expect(isbnValid('83-7327-189-X')).toBe(false);
    expect(isbnValid('0-306-40615-2')).toBe(true);
    expect(isbnValid('080442957X')).toBe(true);
    expect(isbnValid('12345')).toBe(false);
  });

  it('asks for the person and the date of a lent or borrowed copy', () => {
    expect(copyProblem({ status: 'ON_SHELF', person: '', since: '' })).toBeNull();
    expect(copyProblem({ status: 'LENT_TO', person: ' ', since: '2026-11-01' })).toBe(
      'books.copy.problem.person',
    );
    expect(copyProblem({ status: 'BORROWED_FROM', person: '', since: '2026-11-01' })).toBe(
      'books.copy.problem.owner',
    );
    expect(copyProblem({ status: 'LENT_TO', person: 'Ola', since: '' })).toBe(
      'books.copy.problem.date',
    );
    expect(copyProblem({ status: 'LENT_TO', person: 'Ola', since: '2026-11-01' })).toBeNull();
  });

  it('sends only what changed in a PATCH', () => {
    const saved = draftOf(lalka, coverUrl);

    expect(patchRequestOf(saved, saved)).toEqual({});
    expect(patchRequestOf({ ...saved, title: ' Lalka II ' }, saved)).toEqual({ title: 'Lalka II' });
    expect(patchRequestOf({ ...saved, authors: 'Prus, Lem' }, saved)).toEqual({
      authorship: 'NAMED',
      authors: ['Prus', 'Lem'],
    });
    expect(patchRequestOf({ ...saved, authorship: 'UNKNOWN' }, saved)).toEqual({
      authorship: 'UNKNOWN',
      authors: [],
    });
  });

  it('sends all details with cleared fields as null when any detail changed', () => {
    const saved = draftOf(lalka, coverUrl);

    const request = patchRequestOf({ ...saved, rating: null, publisher: ' ' }, saved);

    expect(request).toEqual({
      details: {
        genres: ['Powieść', 'Klasyka'],
        description: 'Warszawa',
        rating: null,
        favorite: true,
        coverColor: '#b3262d',
        edition: {
          isbn: '9788373271890',
          publisher: null,
          publicationYear: 2014,
          publicationDate: '2014-09-10',
          binding: 'HARDCOVER',
          language: 'pl',
          pageCount: 680,
          filmCover: false,
          volumeNumber: null,
          volumeCount: null,
        },
        series: null,
      },
    });
  });

  it('sends the copy with person and date only when it has them', () => {
    const saved = draftOf(lalka, coverUrl);

    expect(
      patchRequestOf({ ...saved, copy: { status: 'ON_SHELF', person: 'Anna', since: '' } }, saved),
    ).toEqual({ copy: { status: 'ON_SHELF' } });
    expect(
      patchRequestOf(
        { ...saved, copy: { status: 'LENT_TO', person: ' Ola ', since: '2026-11-21' } },
        saved,
      ),
    ).toEqual({ copy: { status: 'LENT_TO', person: 'Ola', since: '2026-11-21' } });
  });

  it('sends the finish date only for a finished book that has one', () => {
    const saved = draftOf(lalka, coverUrl);

    expect(
      patchRequestOf({ ...saved, reading: { status: 'FINISHED', finishedOn: '' } }, saved),
    ).toEqual({ reading: { status: 'FINISHED' } });
    expect(
      patchRequestOf({ ...saved, reading: { status: 'READING', finishedOn: '' } }, saved),
    ).toEqual({ reading: { status: 'READING' } });
  });

  it('builds a PUT for a new book that is not read yet', () => {
    const draft = {
      ...emptyDraft('#1c4d2e'),
      title: ' Dune ',
      authors: 'Frank Herbert',
      pages: '412',
    };

    const request = putRequestOf({ ...draft, copy: { status: 'WISHLIST', person: '', since: '' } });

    expect(request.title).toBe('Dune');
    expect(request.authors).toEqual(['Frank Herbert']);
    expect(request.authorship).toBe('NAMED');
    expect(request.details?.edition?.pageCount).toBe(412);
    expect(request.details?.coverColor).toBe('#1c4d2e');
    expect(request.copy).toEqual({ status: 'WISHLIST' });
    expect(request.reading).toEqual({ status: 'NOT_READ' });
  });

  it('builds a PUT for a new book that is being read or already finished', () => {
    const draft = { ...emptyDraft('#1c4d2e'), title: 'Eragon', authors: 'Christopher Paolini' };

    const reading = putRequestOf({ ...draft, reading: { status: 'READING', finishedOn: '' } });
    const finished = putRequestOf({
      ...draft,
      reading: { status: 'FINISHED', finishedOn: '2026-11-30' },
    });

    expect(reading.reading).toEqual({ status: 'READING' });
    expect(finished.reading).toEqual({ status: 'FINISHED', finishedOn: '2026-11-30' });
  });

  it('sends who has a new book that was lent or borrowed', () => {
    const draft = { ...emptyDraft('#1c4d2e'), title: 'Lalka', authors: 'Bolesław Prus' };

    const request = putRequestOf({
      ...draft,
      copy: { status: 'BORROWED_FROM', person: ' Ola ', since: '2026-11-20' },
    });

    expect(request.copy).toEqual({ status: 'BORROWED_FROM', person: 'Ola', since: '2026-11-20' });
  });

  it('asks a new lent book for the person and the date', () => {
    const draft = { ...emptyDraft('#1c4d2e'), title: 'Lalka', authors: 'Bolesław Prus' };

    expect(newBookErrors({ ...draft, copy: { status: 'LENT_TO', person: '', since: '' } })).toEqual(
      { copyPerson: 'books.copy.problem.person' },
    );
    expect(
      newBookErrors({ ...draft, copy: { status: 'LENT_TO', person: 'Ola', since: '' } }),
    ).toEqual({ copySince: 'books.copy.problem.date' });
    expect(newBookErrors(draft)).toEqual({});
  });

  describe('in a series', () => {
    const bloodOfElves: BookView = {
      ...lalka,
      details: {
        ...lalka.details,
        series: {
          id: 's1',
          name: 'Wiedźmin',
          slot: 'PART',
          part: 3,
        },
        edition: { ...lalka.details?.edition, volumeNumber: 1, volumeCount: 2 },
      },
    };

    it('reads the place in the series', () => {
      expect(draftOf(bloodOfElves, coverUrl).series).toEqual({
        id: 's1',
        name: 'Wiedźmin',
        slot: 'PART',
        part: '3',
      });
      expect(draftOf(bloodOfElves, coverUrl).volumeNumber).toBe('1');
      expect(draftOf(bloodOfElves, coverUrl).volumeCount).toBe('2');
    });

    it('sends the place in the series with the details', () => {
      const saved = draftOf(bloodOfElves, coverUrl);
      const unnumbered = { ...saved.series, slot: 'UNNUMBERED' as const };

      const request = patchRequestOf(
        { ...saved, series: unnumbered, volumeNumber: '', volumeCount: '' },
        saved,
      );

      expect(request.details?.series).toEqual({ id: 's1', slot: 'UNNUMBERED', part: null });
      expect(request.details?.edition?.volumeNumber).toBeNull();
      expect(putRequestOf(saved).details?.series).toEqual({ id: 's1', slot: 'PART', part: 3 });
      expect(putRequestOf(saved).details?.edition).toEqual(
        expect.objectContaining({ volumeNumber: 1, volumeCount: 2 }),
      );
      expect(putRequestOf({ ...saved, series: NO_SERIES }).details?.series).toBeUndefined();
    });

    it('wants a part number and a volume within its count', () => {
      const saved = draftOf(bloodOfElves, coverUrl);

      expect(draftErrors(saved)).toEqual({});
      expect(draftErrors({ ...saved, series: { ...saved.series, part: '0' } })).toEqual({
        seriesPart: 'book.validation.seriesPosition',
      });
      expect(draftErrors({ ...saved, volumeNumber: '3' })).toEqual({
        volume: 'book.validation.volume',
      });
      expect(draftErrors({ ...saved, series: NO_SERIES, volumeCount: '' })).toEqual({
        volume: 'book.validation.volume',
      });
      expect(
        draftErrors({ ...saved, series: { ...saved.series, slot: 'EXTRA_AT_END', part: '' } }),
      ).toEqual({});
      expect(draftErrors({ ...saved, series: { ...NO_SERIES, part: 'x' } })).toEqual({});
    });

    it('starts the next part and the next volume from the saved book', () => {
      const saved = draftOf(bloodOfElves, coverUrl);

      const nextPart = nextPartDraft(saved, '#1c4d2e');
      const nextVolume = nextVolumeDraft(saved, '#1c4d2e');

      expect(nextPart.title).toBe('');
      expect(nextPart.authors).toBe('Bolesław Prus');
      expect(nextPart.genres).toBe('Powieść, Klasyka');
      expect(nextPart.color).toBe('#1c4d2e');
      expect(nextPart.series).toEqual({ ...NO_SERIES, id: 's1', name: 'Wiedźmin', part: '4' });
      expect(nextPart.volumeNumber).toBe('');
      expect(nextVolume.series).toEqual(saved.series);
      expect(nextVolume.title).toBe(saved.title);
      expect(nextVolume.volumeNumber).toBe('2');
      expect(canAddNextVolume(saved)).toBe(true);
      expect(canAddNextVolume(nextVolume)).toBe(false);
    });
  });
});
