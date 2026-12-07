import { isLightColor, paletteColorOf } from './book-models';

describe('book models', () => {
  it('names a colour only when it is in the palette', () => {
    expect(paletteColorOf('#1D2F6B')).toBe('DARK_BLUE');
    expect(paletteColorOf('#3a6fd8')).toBeUndefined();
  });

  it('tells light colours that need dark text', () => {
    expect(isLightColor('#efece4')).toBe(true);
    expect(isLightColor('#e8b923')).toBe(true);
    expect(isLightColor('#1d2f6b')).toBe(false);
    expect(isLightColor('#6d28d9')).toBe(false);
  });
});
