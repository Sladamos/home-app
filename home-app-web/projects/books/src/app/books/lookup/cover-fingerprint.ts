const COLUMNS = 8;
const ROWS = 12;
const LARGEST_DIFFERENCE_OF_SAME_COVER = 20;
const LOWEST_COVER_PROPORTION = 1.2;

export type CoverFingerprint = number[];

export interface CoverPicture {
  fingerprint: CoverFingerprint;
  coverShaped: boolean;
}

export function fingerprintOfPixels(rgba: Uint8ClampedArray): CoverFingerprint {
  return Array.from(rgba).filter((_, at) => at % 4 !== 3);
}

export function looksTheSame(first: CoverFingerprint, second: CoverFingerprint): boolean {
  if (first.length !== second.length || first.length === 0) {
    return false;
  }
  const difference = first.reduce((sum, value, at) => sum + Math.abs(value - second[at]), 0);
  return difference / first.length <= LARGEST_DIFFERENCE_OF_SAME_COVER;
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
