import { DOCUMENT, Injectable, inject } from '@angular/core';

const JPEG = 'image/jpeg';
const LONGEST_SIDE = 1600;
const JPEG_QUALITY = 0.85;

@Injectable({ providedIn: 'root' })
export class PhotoFileService {
  private readonly document = inject(DOCUMENT);

  async jpegOf(file: File): Promise<Blob | null> {
    const picture = await createImageBitmap(file).catch(() => null);
    if (!picture) {
      return null;
    }
    const scale = Math.min(1, LONGEST_SIDE / Math.max(picture.width, picture.height));
    const canvas = this.document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(picture.width * scale));
    canvas.height = Math.max(1, Math.round(picture.height * scale));
    const context = canvas.getContext('2d');
    if (context) {
      context.fillStyle = '#fff';
      context.fillRect(0, 0, canvas.width, canvas.height);
      context.imageSmoothingQuality = 'high';
      context.drawImage(picture, 0, 0, canvas.width, canvas.height);
    }
    picture.close();
    return new Promise((resolve) => canvas.toBlob(resolve, JPEG, JPEG_QUALITY));
  }
}
