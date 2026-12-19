import { Injectable, inject } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { EquipmentManual } from '../equipment/equipment-models';

const PDF_PATH = /\.pdf$/i;

@Injectable({ providedIn: 'root' })
export class ManualTextService {
  private readonly translocoService = inject(TranslocoService);

  name({ fileName }: EquipmentManual): string {
    return fileName || this.translocoService.translate('organizer.manual.title');
  }

  source({ link, fileName }: EquipmentManual): string {
    if (fileName || !link) {
      return '';
    }
    const host = this.host(link);
    return PDF_PATH.test(new URL(link).pathname)
      ? this.translocoService.translate('organizer.manual.downloadsFrom', { host })
      : host;
  }

  host(link: string): string {
    return new URL(link).hostname.replace(/^www\./, '');
  }
}
