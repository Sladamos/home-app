import { UploadedFile } from '../photo';

export { photo } from '../photo';

export function pdf(name: string): UploadedFile {
  return { name, mimeType: 'application/pdf', buffer: Buffer.from('%PDF-1.7\n%%EOF') };
}
