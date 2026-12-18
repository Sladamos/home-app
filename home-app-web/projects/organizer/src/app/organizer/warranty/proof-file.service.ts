import { DOCUMENT, Injectable, inject } from '@angular/core';
import { DraftProof, ProofKind } from './warranty-models';

const PDF = 'application/pdf';
const JPEG = 'image/jpeg';
const LONGEST_SIDE = 2000;
const JPEG_QUALITY = 0.85;
const MAX_BYTES = 20 * 1024 * 1024;
const MAX_NAME_LENGTH = 200;

@Injectable({ providedIn: 'root' })
export class ProofFileService {
  private readonly document = inject(DOCUMENT);

  async proofOf(file: File): Promise<DraftProof | null> {
    const pdf = file.type === PDF;
    const content = pdf ? file : await this.photoOf(file);
    if (!content || content.size > MAX_BYTES) {
      return null;
    }
    const kind: ProofKind = pdf ? 'PDF' : 'JPEG';
    const title = file.name.replace(/\.[^.]*$/, '').slice(0, MAX_NAME_LENGTH);
    const name = `${title}${pdf ? '.pdf' : '.jpg'}`;
    return { id: crypto.randomUUID(), name, kind, content, url: URL.createObjectURL(content) };
  }

  forget({ content, url }: DraftProof): void {
    if (content) {
      URL.revokeObjectURL(url);
    }
  }

  private async photoOf(file: File): Promise<Blob | null> {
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
