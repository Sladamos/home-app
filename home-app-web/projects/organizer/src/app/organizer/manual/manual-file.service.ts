import { Injectable, inject } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { ManualFile } from '../equipment/equipment-models';

const PDF = 'application/pdf';
const PDF_NAME = /\.pdf$/i;
const MAX_BYTES = 50 * 1024 * 1024;
const MAX_TITLE_LENGTH = 200;

@Injectable({ providedIn: 'root' })
export class ManualFileService {
  private readonly toastService = inject(ToastService);

  isPdf({ type, name }: File): boolean {
    return type === PDF || PDF_NAME.test(name);
  }

  manualOf(file: File): ManualFile | null {
    if (!this.isPdf(file) || file.size > MAX_BYTES) {
      const params = { name: file.name };
      this.toastService.show({ messageKey: 'organizer.manual.refused', params });
      return null;
    }
    const title = file.name.replace(PDF_NAME, '').slice(0, MAX_TITLE_LENGTH);
    return { name: `${title}.pdf`, content: file };
  }
}
