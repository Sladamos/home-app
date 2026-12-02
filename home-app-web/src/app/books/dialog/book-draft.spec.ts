import { BookView } from '../data/book-models';
import {
  BookDraft,
  changedParts,
  copyProblem,
  draftErrors,
  draftOf,
  emptyDraft,
  isbnValid,
  newBookErrors,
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
    coverColors: ['RED', 'BLACK'],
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
      publisher: 'Znak',
      isbn: '9788373271890',
      pages: '680',
      publicationYear: '2014',
      publicationDate: '2014-09-10',
      binding: 'HARDCOVER',
      language: 'pl',
      filmCover: false,
      description: 'Warszawa',
      colors: ['RED', 'BLACK'],
      photo: { kind: 'saved', coverId: 'c1', url: '/covers/c1' },
    });
  });

  it('starts a new book on the shelf in the given colour', () => {
    const draft = emptyDraft(['DARK_GREEN']);

    expect(draft.copy.status).toBe('ON_SHELF');
    expect(draft.reading.status).toBe('NOT_READ');
    expect(draft.authorship).toBe('NAMED');
    expect(draft.colors).toEqual(['DARK_GREEN']);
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
    expect(draft.colors).toEqual(['PURPLE']);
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

  it('sends all details when any detail changed', () => {
    const saved = draftOf(lalka, coverUrl);

    const request = patchRequestOf({ ...saved, rating: null, publisher: ' ' }, saved);

    expect(request).toEqual({
      details: {
        genres: ['Powieść', 'Klasyka'],
        description: 'Warszawa',
        rating: undefined,
        favorite: true,
        coverColors: ['RED', 'BLACK'],
        edition: {
          isbn: '9788373271890',
          publisher: undefined,
          publicationYear: 2014,
          publicationDate: '2014-09-10',
          binding: 'HARDCOVER',
          language: 'pl',
          pageCount: 680,
          filmCover: false,
        },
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
      ...emptyDraft(['DARK_GREEN']),
      title: ' Dune ',
      authors: 'Frank Herbert',
      pages: '412',
    };

    const request = putRequestOf({ ...draft, copy: { status: 'WISHLIST', person: '', since: '' } });

    expect(request.title).toBe('Dune');
    expect(request.authors).toEqual(['Frank Herbert']);
    expect(request.authorship).toBe('NAMED');
    expect(request.details?.edition?.pageCount).toBe(412);
    expect(request.details?.coverColors).toEqual(['DARK_GREEN']);
    expect(request.copy).toEqual({ status: 'WISHLIST' });
    expect(request.reading).toEqual({ status: 'NOT_READ' });
  });

  it('sends who has a new book that was lent or borrowed', () => {
    const draft = { ...emptyDraft(['DARK_GREEN']), title: 'Lalka', authors: 'Bolesław Prus' };

    const request = putRequestOf({
      ...draft,
      copy: { status: 'BORROWED_FROM', person: ' Ola ', since: '2026-11-20' },
    });

    expect(request.copy).toEqual({ status: 'BORROWED_FROM', person: 'Ola', since: '2026-11-20' });
  });

  it('asks a new lent book for the person and the date', () => {
    const draft = { ...emptyDraft(['DARK_GREEN']), title: 'Lalka', authors: 'Bolesław Prus' };

    expect(newBookErrors({ ...draft, copy: { status: 'LENT_TO', person: '', since: '' } })).toEqual(
      { copyPerson: 'books.copy.problem.person' },
    );
    expect(
      newBookErrors({ ...draft, copy: { status: 'LENT_TO', person: 'Ola', since: '' } }),
    ).toEqual({ copySince: 'books.copy.problem.date' });
    expect(newBookErrors(draft)).toEqual({});
  });
});
