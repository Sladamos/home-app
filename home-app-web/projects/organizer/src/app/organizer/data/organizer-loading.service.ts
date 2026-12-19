import { Injectable, computed, inject } from '@angular/core';
import { StickyNoteService } from '../note/sticky-note.service';
import { WarrantyService } from '../warranty/warranty.service';
import { OrganizerLoading, OrganizerService } from './organizer.service';

@Injectable({ providedIn: 'root' })
export class OrganizerLoadingService {
  private readonly organizerService = inject(OrganizerService);
  private readonly warrantyService = inject(WarrantyService);
  private readonly stickyNoteService = inject(StickyNoteService);

  readonly loading = computed<OrganizerLoading>(() => {
    const parts = [
      this.organizerService.loading(),
      this.warrantyService.loading(),
      this.stickyNoteService.loading(),
    ];
    if (parts.includes('FAILED')) {
      return 'FAILED';
    }
    return parts.includes('LOADING') ? 'LOADING' : 'READY';
  });
  readonly ready = computed(() => this.loading() === 'READY');

  load(): void {
    this.organizerService.load();
    this.warrantyService.load();
    this.stickyNoteService.load();
  }

  reload(): void {
    this.organizerService.reload();
    this.warrantyService.reload();
    this.stickyNoteService.reload();
  }
}
