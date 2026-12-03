import { EditionProposal, GenreView } from '../data/book-models';
import { BookDraft, emptyDraft } from '../dialog/book-draft';
import { appliedLookup, chosenCount, genreChoicesOf, lookupRowsOf } from './lookup-proposal';

const PROPOSAL: EditionProposal = {
  titles: ['Sezon burz', 'Sezon Burz II'],
  authors: ['Andrzej Sapkowski'],
  publishers: ['SuperNowa'],
  publicationYears: [2013, 2014],
  pageCounts: [404],
  language: 'pl',
  binding: 'HARDCOVER',
  series: { name: 'Wiedźmin', part: 8 },
  genres: ['fantasy', 'Kryminal', 'Powieść grozy'],
  covers: [{ key: 'library', otherEdition: false }],
};

const KNOWN: GenreView[] = [
  { id: '1', name: 'Fantasy', books: 30 },
  { id: '2', name: 'Kryminał', books: 4 },
];

function draftWith(change: Partial<BookDraft>): BookDraft {
  return { ...emptyDraft('#123456'), ...change };
}

describe('lookup proposal', () => {
  it('offers every found field and ticks only the empty ones', () => {
    const rows = lookupRowsOf(draftWith({ publisher: 'Supernowa sp. z o.o.' }), PROPOSAL);

    expect(rows.map((row) => row.field)).toEqual([
      'title',
      'authors',
      'publisher',
      'publicationYear',
      'pages',
      'language',
      'binding',
      'series',
    ]);
    expect(rows.find((row) => row.field === 'title')?.chosen).toBe(true);
    expect(rows.find((row) => row.field === 'publisher')?.chosen).toBe(false);
    expect(rows.find((row) => row.field === 'title')?.options).toEqual([
      'Sezon burz',
      'Sezon Burz II',
    ]);
  });

  it('skips fields that already say the same', () => {
    const rows = lookupRowsOf(
      draftWith({ title: 'sezon  BURZ', publicationYear: '2014', pages: '404' }),
      PROPOSAL,
    );

    expect(rows.map((row) => row.field)).not.toContain('title');
    expect(rows.map((row) => row.field)).not.toContain('publicationYear');
    expect(rows.map((row) => row.field)).not.toContain('pages');
  });

  it('uses the stored spelling of known genres and leaves out the ones the book has', () => {
    const choices = genreChoicesOf(draftWith({ genres: 'Fantasy' }), PROPOSAL, KNOWN);

    expect(choices).toEqual([
      { name: 'Kryminał', chosen: false },
      { name: 'Powieść grozy', chosen: false },
    ]);
    expect(genreChoicesOf(draftWith({}), PROPOSAL, KNOWN).every((genre) => genre.chosen)).toBe(
      true,
    );
  });

  it('fills the draft with the chosen and corrected values', () => {
    const draft = draftWith({ authorship: 'UNKNOWN', genres: 'Fantasy' });
    const rows = lookupRowsOf(draft, PROPOSAL).map((row) =>
      row.field === 'publisher' ? { ...row, value: 'superNOWA' } : row,
    );
    const genres = genreChoicesOf(draft, PROPOSAL, KNOWN).map((genre) => ({
      ...genre,
      chosen: genre.name === 'Kryminał',
    }));

    const applied = appliedLookup(draft, { rows, genres, photo: null }, (name) =>
      name === 'Wiedźmin' ? 'series-1' : '',
    );

    expect(applied.title).toBe('Sezon burz');
    expect(applied.authorship).toBe('NAMED');
    expect(applied.authors).toBe('Andrzej Sapkowski');
    expect(applied.publisher).toBe('superNOWA');
    expect(applied.publicationYear).toBe('2013');
    expect(applied.binding).toBe('HARDCOVER');
    expect(applied.series).toEqual({ id: 'series-1', name: 'Wiedźmin', slot: 'PART', part: '8' });
    expect(applied.genres).toBe('Fantasy, Kryminał');
    expect(chosenCount({ rows, genres }, true)).toBe(10);
  });

  it('keeps fields that were not chosen', () => {
    const draft = draftWith({ title: 'Mój tytuł' });
    const rows = lookupRowsOf(draft, PROPOSAL).map((row) => ({ ...row, chosen: false }));

    const applied = appliedLookup(draft, { rows, genres: [], photo: null }, () => '');

    expect(applied).toEqual(draft);
  });

  it('puts the volume found in the title into the volume of the book', () => {
    const proposal: EditionProposal = { titles: ['Potop'], volume: 1, covers: [] };
    const rows = lookupRowsOf(draftWith({}), proposal);

    const applied = appliedLookup(draftWith({}), { rows, genres: [], photo: null }, () => '');

    expect(rows.map((row) => row.field)).toEqual(['title', 'volume']);
    expect(applied.title).toBe('Potop');
    expect(applied.volumeNumber).toBe('1');
  });
});
