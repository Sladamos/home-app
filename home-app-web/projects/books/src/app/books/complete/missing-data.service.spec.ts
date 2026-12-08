import { TestBed } from '@angular/core/testing';
import { IncompleteBook } from '../data/book-models';
import { MissingDataService } from './missing-data.service';

describe('MissingDataService', () => {
  let missingDataService: MissingDataService;
  const dune: IncompleteBook = { id: '1', title: 'Diuna', missing: ['ISBN', 'COVER'] };
  const doll: IncompleteBook = { id: '2', title: 'Lalka', missing: ['COVER'] };
  const revenge: IncompleteBook = { id: '3', title: 'Zemsta', missing: ['RATING'] };

  beforeEach(() => {
    missingDataService = TestBed.inject(MissingDataService);
  });

  it('counts the books missing each kind of data', () => {
    const counts = missingDataService.countsOf([dune, doll, revenge]);

    expect(counts.find((count) => count.data === 'COVER')?.books).toBe(2);
    expect(counts.find((count) => count.data === 'ISBN')?.books).toBe(1);
    expect(counts.find((count) => count.data === 'PUBLISHER')?.books).toBe(0);
    expect(counts.map((count) => count.data)[0]).toBe('ISBN');
  });

  it('picks the books missing any chosen data with only the chosen gaps', () => {
    const books = missingDataService.booksMissing([dune, doll, revenge], ['ISBN', 'RATING']);

    expect(books).toEqual([
      { id: '1', title: 'Diuna', missing: ['ISBN'] },
      { id: '3', title: 'Zemsta', missing: ['RATING'] },
    ]);
  });

  it('picks nothing when nothing is chosen', () => {
    expect(missingDataService.booksMissing([dune, doll], [])).toEqual([]);
  });

  it('orders the kinds of data by their names in the chosen language', () => {
    const names: Record<string, string> = {
      ISBN: 'ISBN',
      COVER: 'Okładka',
      RATING: 'Ocena',
      BINDING: 'Oprawa',
      LANGUAGE: 'Język',
    };
    const counts = missingDataService
      .countsOf([dune])
      .filter((count) => names[count.data] !== undefined);

    const ordered = missingDataService.byName(counts, {
      language: 'pl',
      nameOf: (data) => names[data],
    });

    expect(ordered.map((count) => names[count.data])).toEqual([
      'ISBN',
      'Język',
      'Ocena',
      'Okładka',
      'Oprawa',
    ]);
  });
});
