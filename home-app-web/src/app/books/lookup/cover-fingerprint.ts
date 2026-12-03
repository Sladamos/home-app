const COLUMNS = 9;
const ROWS = 8;
const MOST_DIFFERENT_BITS_OF_SAME_COVER = 10;

const LOWEST_COVER_PROPORTION = 1.2;

export type CoverFingerprint = boolean[];

export interface CoverPicture {
  fingerprint: CoverFingerprint;
  coverShaped: boolean;
}

export function fingerprintOfPixels(rgba: Uint8ClampedArray): CoverFingerprint {
  const brightness: number[] = [];
  for (let at = 0; at < COLUMNS * ROWS; at++) {
    const red = rgba[at * 4];
    const green = rgba[at * 4 + 1];
    const blue = rgba[at * 4 + 2];
    brightness.push(red * 0.299 + green * 0.587 + blue * 0.114);
  }
  const bits: boolean[] = [];
  for (let row = 0; row < ROWS; row++) {
    for (let column = 0; column < COLUMNS - 1; column++) {
      const left = brightness[row * COLUMNS + column];
      const right = brightness[row * COLUMNS + column + 1];
      bits.push(left > right);
    }
  }
  return bits;
}

export function looksTheSame(first: CoverFingerprint, second: CoverFingerprint): boolean {
  const differentBits = first.filter((bit, at) => bit !== second[at]).length;
  return differentBits <= MOST_DIFFERENT_BITS_OF_SAME_COVER;
}

export async function pictureOf(file: Blob): Promise<CoverPicture | null> {
  try {
    const picture = await createImageBitmap(file);
    const canvas = document.createElement('canvas');
    canvas.width = COLUMNS;
    canvas.height = ROWS;
    const context = canvas.getContext('2d');
    if (!context) {
      return null;
    }
    context.drawImage(picture, 0, 0, COLUMNS, ROWS);
    const coverShaped = picture.height / picture.width >= LOWEST_COVER_PROPORTION;
    picture.close();
    const fingerprint = fingerprintOfPixels(context.getImageData(0, 0, COLUMNS, ROWS).data);
    return { fingerprint, coverShaped };
  } catch {
    return null;
  }
}
