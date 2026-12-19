import { Injectable, inject } from '@angular/core';
import { PhotoFileService } from '../shared/photo-file.service';
import { DraftProof, ProofKind } from './warranty-models';

const PDF = 'application/pdf';
const MAX_BYTES = 20 * 1024 * 1024;
const MAX_NAME_LENGTH = 200;

@Injectable({ providedIn: 'root' })
export class ProofFileService {
  private readonly photoFileService = inject(PhotoFileService);

  async proofOf(file: File): Promise<DraftProof | null> {
    const pdf = file.type === PDF;
    const content = pdf ? file : await this.photoFileService.jpegOf(file);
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
}
