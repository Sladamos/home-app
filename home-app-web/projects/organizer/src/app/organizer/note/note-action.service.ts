import { Injectable, inject } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { NoteWritingService } from './note-writing.service';
import { StickyNoteService } from './sticky-note.service';

@Injectable({ providedIn: 'root' })
export class NoteActionService {
  private readonly stickyNoteService = inject(StickyNoteService);
  private readonly noteWritingService = inject(NoteWritingService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly toastService = inject(ToastService);

  settle(id: string): void {
    this.noteWritingService.leave(() => {
      const settling = this.stickyNoteService.moveToTrash(id);
      this.organizerSavingService.save(settling, () =>
        this.toastService.show({
          messageKey: 'organizer.note.settled',
          undo: () => this.restore(id),
        }),
      );
    });
  }

  restore(id: string): void {
    const restoring = this.stickyNoteService.restoreFromTrash(id);
    this.organizerSavingService.save(restoring, () =>
      this.toastService.show({ messageKey: 'organizer.note.restored' }),
    );
  }

  moveToPlaceOf(movedId: string, replacedId: string): void {
    const moving = this.stickyNoteService.moveToPlaceOf(movedId, replacedId);
    this.organizerSavingService.save(moving, () => undefined);
  }
}
