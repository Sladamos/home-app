import { BookSummary, SeriesSlot } from '../data/book-models';
import { nextPartDraft } from './next-part-draft';

const WITCHER = { id: 's1', name: 'Wiedźmin', mainGenres: ['fantasy'] };
const COLOR = '#1c4d2e';

function book(
  id: string,
  slot: SeriesSlot,
  part: number | undefined,
  publisher: string,
): BookSummary {
  return {
    id,
    title: id,
    authors: { authorship: 'NAMED', names: ['Andrzej Sapkowski'] },
    details: {
      genres: ['fantasy', 'przygodowa'],
      series: { id: 's1', name: 'Wiedźmin', slot, part },
      edition: { publisher, binding: 'HARDCOVER', language: 'polski' },
    },
  };
}

describe('next part of a series', () => {
  it('copies the authors, genres, publisher, binding and language of the last part', () => {
    const draft = nextPartDraft(
      [book('krew', 'PART', 3, 'superNOWA'), book('ostatnie', 'PART', 1, 'Reporter')],
      WITCHER,
      COLOR,
    );

    expect(draft.authors).toBe('Andrzej Sapkowski');
    expect(draft.authorship).toBe('NAMED');
    expect(draft.genres).toBe('fantasy, przygodowa');
    expect(draft.publisher).toBe('superNOWA');
    expect(draft.binding).toBe('HARDCOVER');
    expect(draft.language).toBe('polski');
    expect(draft.series).toEqual({ id: 's1', name: 'Wiedźmin', slot: 'PART', part: '4' });
  });

  it('starts a new book: no title, ISBN or reading carried over', () => {
    const draft = nextPartDraft([book('krew', 'PART', 3, 'superNOWA')], WITCHER, COLOR);

    expect(draft.title).toBe('');
    expect(draft.isbn).toBe('');
    expect(draft.color).toBe(COLOR);
  });

  it('copies from the last book when no part is numbered', () => {
    const draft = nextPartDraft(
      [
        book('opowiadania', 'UNNUMBERED', undefined, 'Reporter'),
        book('mapa', 'UNNUMBERED', undefined, 'superNOWA'),
      ],
      WITCHER,
      COLOR,
    );

    expect(draft.publisher).toBe('superNOWA');
    expect(draft.series.part).toBe('1');
  });

  it('leaves the publisher empty when the last part has none', () => {
    const lastPart: BookSummary = {
      ...book('krew', 'PART', 3, ''),
      details: {
        genres: ['fantasy'],
        series: { id: 's1', name: 'Wiedźmin', slot: 'PART', part: 3 },
      },
    };

    const draft = nextPartDraft([lastPart], WITCHER, COLOR);

    expect(draft.publisher).toBe('');
    expect(draft.binding).toBeNull();
    expect(draft.language).toBe('');
  });

  it('falls back to the main genres of the series when the last part has none', () => {
    const lastPart: BookSummary = {
      ...book('krew', 'PART', 3, 'superNOWA'),
      details: { series: { id: 's1', name: 'Wiedźmin', slot: 'PART', part: 3 } },
    };

    const draft = nextPartDraft([lastPart], WITCHER, COLOR);

    expect(draft.genres).toBe('fantasy');
  });

  it('starts the first part of a series that has no books yet', () => {
    const draft = nextPartDraft([], WITCHER, COLOR);

    expect(draft.authors).toBe('');
    expect(draft.authorship).toBe('NAMED');
    expect(draft.genres).toBe('fantasy');
    expect(draft.publisher).toBe('');
    expect(draft.series).toEqual({ id: 's1', name: 'Wiedźmin', slot: 'PART', part: '1' });
  });
});
