import { DOCUMENT, Injectable, inject } from '@angular/core';
import { ContentBox, IconFrameService } from './icon-frame.service';

const SIDE = 128;
const LONGEST_READ_SIDE = 512;
const MARGIN = 10;

@Injectable({ providedIn: 'root' })
export class OwnIconService {
  private readonly document = inject(DOCUMENT);
  private readonly iconFrameService = inject(IconFrameService);

  async read(file: Blob): Promise<string> {
    const address = URL.createObjectURL(file);
    try {
      const image = this.document.createElement('img');
      image.src = address;
      await image.decode();
      return this.iconOf(image);
    } finally {
      URL.revokeObjectURL(address);
    }
  }

  private iconOf(image: HTMLImageElement): string {
    const source = this.readable(image);
    const sourceContext = source.getContext('2d', { willReadFrequently: true });
    const icon = this.document.createElement('canvas');
    icon.width = SIDE;
    icon.height = SIDE;
    const iconContext = icon.getContext('2d');
    if (!sourceContext || !iconContext) {
      return icon.toDataURL('image/png');
    }
    const pixels = sourceContext.getImageData(0, 0, source.width, source.height);
    const frame = this.iconFrameService.frameOf(pixels);
    if (frame.background) {
      iconContext.fillStyle = frame.background;
      iconContext.fillRect(0, 0, SIDE, SIDE);
    }
    const trimmed = frame.content.width < source.width || frame.content.height < source.height;
    const place = trimmed ? this.fitted(frame.content) : this.covering(frame.content);
    iconContext.drawImage(
      source,
      place.cut.x,
      place.cut.y,
      place.cut.width,
      place.cut.height,
      place.into.x,
      place.into.y,
      place.into.width,
      place.into.height,
    );
    return icon.toDataURL('image/png');
  }

  private readable(image: HTMLImageElement): HTMLCanvasElement {
    const width = image.naturalWidth || SIDE;
    const height = image.naturalHeight || SIDE;
    const scale = Math.min(1, LONGEST_READ_SIDE / Math.max(width, height));
    const canvas = this.document.createElement('canvas');
    canvas.width = Math.max(1, Math.round(width * scale));
    canvas.height = Math.max(1, Math.round(height * scale));
    canvas.getContext('2d')?.drawImage(image, 0, 0, canvas.width, canvas.height);
    return canvas;
  }

  private fitted(content: ContentBox): { cut: ContentBox; into: ContentBox } {
    const room = SIDE - 2 * MARGIN;
    const scale = room / Math.max(content.width, content.height);
    const width = content.width * scale;
    const height = content.height * scale;
    return {
      cut: content,
      into: { x: (SIDE - width) / 2, y: (SIDE - height) / 2, width, height },
    };
  }

  private covering(content: ContentBox): { cut: ContentBox; into: ContentBox } {
    const side = Math.min(content.width, content.height);
    return {
      cut: {
        x: content.x + (content.width - side) / 2,
        y: content.y + (content.height - side) / 2,
        width: side,
        height: side,
      },
      into: { x: 0, y: 0, width: SIDE, height: SIDE },
    };
  }
}
