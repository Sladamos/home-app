import { GenreView } from '../data/book-models';
import { genreKeyOf, genreSuggestions, lookalikeOf, storedGenreOf } from './genre-match';

const KNOWN: GenreView[] = [
  { name: 'Fantasy', books: 20 },
  { name: 'Sci-Fi', books: 6 },
  { name: 'Science Fiction', books: 3 },
  { name: 'Literatura piękna', books: 4 },
  { name: 'Kryminał', books: 2 },
];

describe('genre matching', () => {
  it('ignores case, spaces, hyphens, dots and Polish letters in the key', () => {
    expect(genreKeyOf('Młodzieżowa')).toBe(genreKeyOf('Mlodziezowa'));
    expect(genreKeyOf('Łódź')).toBe('lodz');
    expect(genreKeyOf(' Sci-Fi ')).toBe('scifi');
    expect(genreKeyOf('SCI. FI')).toBe('scifi');
    expect(genreKeyOf('sci_fi')).toBe('scifi');
  });

  it('finds the stored spelling of a genre typed differently', () => {
    expect(storedGenreOf('scifi', KNOWN)).toBe('Sci-Fi');
    expect(storedGenreOf('fantasy', KNOWN)).toBe('Fantasy');
    expect(storedGenreOf('kryminal', KNOWN)).toBe('Kryminał');
    expect(storedGenreOf('Horror', KNOWN)).toBeUndefined();
  });

  it('suggests genres starting with what is typed, the more used first', () => {
    expect(genreSuggestions('Sci', KNOWN, [])).toEqual(['Sci-Fi', 'Science Fiction']);
    expect(genreSuggestions('f', KNOWN, [])).toEqual(['Fantasy', 'Sci-Fi', 'Science Fiction']);
  });

  it('suggests genres by a later word and by a typo', () => {
    expect(genreSuggestions('piękna', KNOWN, [])).toEqual(['Literatura piękna']);
    expect(genreSuggestions('Fnatas', KNOWN, [])).toEqual(['Fantasy']);
  });

  it('does not suggest genres already chosen', () => {
    expect(genreSuggestions('sci', KNOWN, ['sci fi'])).toEqual(['Science Fiction']);
    expect(genreSuggestions('  ', KNOWN, [])).toEqual([]);
  });

  it('points out a new genre that looks like a typo of a known one', () => {
    expect(lookalikeOf('Fantay', KNOWN)).toEqual({ typed: 'Fantay', genre: 'Fantasy' });
    expect(lookalikeOf('Krymnał', KNOWN)).toEqual({ typed: 'Krymnał', genre: 'Kryminał' });
    expect(lookalikeOf('Kryminal', KNOWN)).toBeUndefined();
    expect(lookalikeOf('fantasy', KNOWN)).toBeUndefined();
    expect(lookalikeOf('Horror', KNOWN)).toBeUndefined();
  });
});
