import { Injectable, computed, inject } from '@angular/core';
import { EquipmentService } from '../equipment/equipment.service';
import { StickyNoteService } from '../note/sticky-note.service';
import { NotePageService } from '../page/note-page.service';
import { WarrantyService } from '../warranty/warranty.service';
import { OrganizerLoading, OrganizerService } from './organizer.service';

@Injectable({ providedIn: 'root' })
export class OrganizerLoadingService {
  private readonly organizerService = inject(OrganizerService);
  private readonly warrantyService = inject(WarrantyService);
  private readonly equipmentService = inject(EquipmentService);
  private readonly stickyNoteService = inject(StickyNoteService);

  private readonly notePageService = inject(NotePageService);

  readonly loading = computed<OrganizerLoading>(() => {
    const parts = [
      this.organizerService.loading(),
      this.warrantyService.loading(),
      this.equipmentService.loading(),
      this.stickyNoteService.loading(),
      this.notePageService.loading(),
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
    this.equipmentService.load();
    this.stickyNoteService.load();
    this.notePageService.load();
  }

  reload(): void {
    this.organizerService.reload();
    this.warrantyService.reload();
    this.equipmentService.reload();
    this.stickyNoteService.reload();
    this.notePageService.reload();
  }
}
