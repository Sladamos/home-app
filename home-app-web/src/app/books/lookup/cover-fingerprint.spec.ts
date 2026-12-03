import { fingerprintOfPixels, looksTheSame } from './cover-fingerprint';

function picture(shadeAt: (column: number, row: number) => number): Uint8ClampedArray {
  const rgba = new Uint8ClampedArray(9 * 8 * 4);
  for (let row = 0; row < 8; row++) {
    for (let column = 0; column < 9; column++) {
      const at = (row * 9 + column) * 4;
      const shade = shadeAt(column, row);
      rgba.set([shade, shade, shade, 255], at);
    }
  }
  return rgba;
}

describe('cover fingerprint', () => {
  it('sees two scans of one cover as the same and another cover as different', () => {
    const cover = fingerprintOfPixels(picture((column, row) => (column * 29 + row * 7) % 256));
    const otherScan = fingerprintOfPixels(
      picture((column, row) => Math.min(255, ((column * 29 + row * 7) % 256) + 12)),
    );
    const otherCover = fingerprintOfPixels(
      picture((column, row) => 255 - ((column * 29 + row * 7) % 256)),
    );

    expect(looksTheSame(cover, otherScan)).toBe(true);
    expect(looksTheSame(cover, otherCover)).toBe(false);
  });
});
