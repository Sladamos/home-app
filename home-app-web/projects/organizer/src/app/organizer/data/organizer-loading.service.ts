import { Injectable, computed, inject } from '@angular/core';
import { WarrantyService } from '../warranty/warranty.service';
import { OrganizerLoading, OrganizerService } from './organizer.service';

@Injectable({ providedIn: 'root' })
export class OrganizerLoadingService {
  private readonly organizerService = inject(OrganizerService);
  private readonly warrantyService = inject(WarrantyService);

  readonly loading = computed<OrganizerLoading>(() => {
    const parts = [this.organizerService.loading(), this.warrantyService.loading()];
    if (parts.includes('FAILED')) {
      return 'FAILED';
    }
    return parts.includes('LOADING') ? 'LOADING' : 'READY';
  });
  readonly ready = computed(() => this.loading() === 'READY');

  load(): void {
    this.organizerService.load();
    this.warrantyService.load();
  }

  reload(): void {
    this.organizerService.reload();
    this.warrantyService.reload();
  }
}
