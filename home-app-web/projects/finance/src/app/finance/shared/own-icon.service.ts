import { DOCUMENT, Injectable, inject } from '@angular/core';

const LONGEST_SIDE = 128;

@Injectable({ providedIn: 'root' })
export class OwnIconService {
  private readonly document = inject(DOCUMENT);

  async read(file: File): Promise<string> {
    const address = URL.createObjectURL(file);
    try {
      const image = this.document.createElement('img');
      image.src = address;
      await image.decode();
      return this.shrink(image);
    } finally {
      URL.revokeObjectURL(address);
    }
  }

  private shrink(image: HTMLImageElement): string {
    const width = image.naturalWidth || LONGEST_SIDE;
    const height = image.naturalHeight || LONGEST_SIDE;
    const scale = LONGEST_SIDE / Math.max(width, height);
    const canvas = this.document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(width * scale));
    canvas.height = Math.max(1, Math.round(height * scale));
    canvas.getContext('2d')?.drawImage(image, 0, 0, canvas.width, canvas.height);
    return canvas.toDataURL('image/png');
  }
}
