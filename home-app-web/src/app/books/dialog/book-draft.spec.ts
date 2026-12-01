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
  authors: ['Bolesław Prus'],
  details: {
    genres: ['Powieść', 'Klasyka'],
    isbn: '9788373271890',
    publisher: 'Znak',
    pageCount: 680,
    rating: 4,
    favorite: true,
    coverColor: '#8b1e2d',
    description: 'Warszawa',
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
      authors: 'Bolesław Prus',
      genres: 'Powieść, Klasyka',
      publisher: 'Znak',
      isbn: '9788373271890',
      pages: '680',
      description: 'Warszawa',
      color: '#8b1e2d',
      photo: { kind: 'saved', coverId: 'c1', url: '/covers/c1' },
    });
  });

  it('starts a new book on the shelf in the given colour', () => {
    const draft = emptyDraft('#1f5f4a');

    expect(draft.copy.status).toBe('ON_SHELF');
    expect(draft.reading.status).toBe('NOT_READ');
    expect(draft.color).toBe('#1f5f4a');
    expect(draft.photo).toEqual({ kind: 'none' });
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
        description: 'x'.repeat(301),
      }),
    );

    expect(errors).toEqual({
      title: 'book.validation.title',
      authors: 'book.authors.required',
      isbn: 'book.validation.isbn',
      pages: 'book.validation.pages',
      description: 'book.validation.description',
    });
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
      authors: ['Prus', 'Lem'],
    });
  });

  it('sends all details when any detail changed', () => {
    const saved = draftOf(lalka, coverUrl);

    const request = patchRequestOf({ ...saved, rating: null, publisher: ' ' }, saved);

    expect(request).toEqual({
      details: {
        genres: ['Powieść', 'Klasyka'],
        isbn: '9788373271890',
        description: 'Warszawa',
        publisher: undefined,
        pageCount: 680,
        rating: undefined,
        favorite: true,
        coverColor: '#8b1e2d',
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
      ...emptyDraft('#1f5f4a'),
      title: ' Dune ',
      authors: 'Frank Herbert',
      pages: '412',
    };

    const request = putRequestOf({ ...draft, copy: { status: 'WISHLIST', person: '', since: '' } });

    expect(request.title).toBe('Dune');
    expect(request.authors).toEqual(['Frank Herbert']);
    expect(request.details?.pageCount).toBe(412);
    expect(request.copy).toEqual({ status: 'WISHLIST' });
    expect(request.reading).toEqual({ status: 'NOT_READ' });
  });

  it('sends who has a new book that was lent or borrowed', () => {
    const draft = { ...emptyDraft('#1f5f4a'), title: 'Lalka', authors: 'Bolesław Prus' };

    const request = putRequestOf({
      ...draft,
      copy: { status: 'BORROWED_FROM', person: ' Ola ', since: '2026-11-20' },
    });

    expect(request.copy).toEqual({ status: 'BORROWED_FROM', person: 'Ola', since: '2026-11-20' });
  });

  it('asks a new lent book for the person and the date', () => {
    const draft = { ...emptyDraft('#1f5f4a'), title: 'Lalka', authors: 'Bolesław Prus' };

    expect(newBookErrors({ ...draft, copy: { status: 'LENT_TO', person: '', since: '' } })).toEqual(
      { copyPerson: 'books.copy.problem.person' },
    );
    expect(
      newBookErrors({ ...draft, copy: { status: 'LENT_TO', person: 'Ola', since: '' } }),
    ).toEqual({ copySince: 'books.copy.problem.date' });
    expect(newBookErrors(draft)).toEqual({});
  });
});
