import { fingerprintOfPixels, looksTheSame } from './cover-fingerprint';

function picture(colourAt: (column: number, row: number) => number[]): Uint8ClampedArray {
  const rgba = new Uint8ClampedArray(8 * 12 * 4);
  for (let row = 0; row < 12; row++) {
    for (let column = 0; column < 8; column++) {
      rgba.set([...colourAt(column, row), 255], (row * 8 + column) * 4);
    }
  }
  return rgba;
}

describe('cover fingerprint', () => {
  it('sees two scans of one cover as the same and another cover as different', () => {
    const redCover = fingerprintOfPixels(picture((column, row) => [150 + row, 20 + column, 25]));
    const lighterScan = fingerprintOfPixels(picture((column, row) => [165 + row, 32 + column, 40]));
    const whiteCover = fingerprintOfPixels(picture(() => [235, 230, 225]));

    expect(looksTheSame(redCover, lighterScan)).toBe(true);
    expect(looksTheSame(redCover, whiteCover)).toBe(false);
  });
});
