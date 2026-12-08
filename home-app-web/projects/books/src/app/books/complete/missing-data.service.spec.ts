import { TestBed } from '@angular/core/testing';
import { IncompleteBook } from '../data/book-models';
import { MissingDataService } from './missing-data.service';

describe('MissingDataService', () => {
  let missingDataService: MissingDataService;
  const dune: IncompleteBook = { id: '1', title: 'Diuna', missing: ['ISBN', 'COVER'] };
  const doll: IncompleteBook = { id: '2', title: 'Lalka', missing: ['COVER'] };
  const revenge: IncompleteBook = { id: '3', title: 'Zemsta', missing: ['DESCRIPTION'] };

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
    const books = missingDataService.booksMissing([dune, doll, revenge], ['ISBN', 'DESCRIPTION']);

    expect(books).toEqual([
      { id: '1', title: 'Diuna', missing: ['ISBN'] },
      { id: '3', title: 'Zemsta', missing: ['DESCRIPTION'] },
    ]);
  });

  it('picks nothing when nothing is chosen', () => {
    expect(missingDataService.booksMissing([dune, doll], [])).toEqual([]);
  });
});
