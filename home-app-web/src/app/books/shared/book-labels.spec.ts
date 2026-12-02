import { hasPerson, reachableCopy } from './book-labels';

describe('book labels', () => {
  it('knows which copy states name a person', () => {
    expect(hasPerson('LENT_TO')).toBe(true);
    expect(hasPerson('BORROWED_FROM')).toBe(true);
    expect(hasPerson('RETURNED_TO_OWNER')).toBe(true);
    expect(hasPerson('ON_SHELF')).toBe(false);
    expect(hasPerson('WISHLIST')).toBe(false);
  });

  it('offers only the copy changes the library allows', () => {
    expect(reachableCopy('ON_SHELF')).toEqual(['ON_SHELF', 'LENT_TO']);
    expect(reachableCopy('LENT_TO')).toEqual(['LENT_TO', 'ON_SHELF']);
    expect(reachableCopy('BORROWED_FROM')).toEqual([
      'BORROWED_FROM',
      'RETURNED_TO_OWNER',
      'ON_SHELF',
    ]);
    expect(reachableCopy('WISHLIST')).toEqual(['WISHLIST', 'ON_SHELF', 'BORROWED_FROM']);
  });
});
