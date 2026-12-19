import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { OrganizerSavingService } from '../shared/organizer-saving.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { StickyNoteContent, StickyNotePlan } from './note-models';
import { StickyNoteService } from './sticky-note.service';

export interface WrittenNote extends StickyNotePlan {
  readonly added: boolean;
  readonly start: StickyNoteContent;
}

@Injectable({ providedIn: 'root' })
export class NoteWritingService {
  private readonly stickyNoteService = inject(StickyNoteService);
  private readonly organizerSavingService = inject(OrganizerSavingService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  private readonly current = signal<WrittenNote | null>(null);

  readonly written = this.current.asReadonly();
  readonly changed = computed(() => {
    const written = this.current();
    if (!written) {
      return false;
    }
    const text = written.text.trim();
    const repainted = written.colour !== written.start.colour;
    return text !== written.start.text || (repainted && !written.added);
  });

  add(): void {
    this.leave(() => {
      const colour = this.stickyNoteService.notes().at(0)?.colour ?? 'YELLOW';
      const start = { text: '', colour };
      this.current.set({ ...start, start, id: crypto.randomUUID(), added: true });
    });
  }

  edit({ id, text, colour }: StickyNotePlan): void {
    const start = { text, colour };
    this.leave(() => this.current.set({ ...start, start, id, added: false }));
  }

  change(change: Partial<StickyNoteContent>): void {
    this.current.update((written) => written && { ...written, ...change });
  }

  save(): void {
    const written = this.current();
    const text = written?.text.trim();
    if (!written || !text) {
      return;
    }
    if (!this.changed()) {
      this.current.set(null);
      return;
    }
    const { id, colour, added } = written;
    const saving = this.stickyNoteService.save({ id, text, colour });
    this.organizerSavingService.save(saving, () => {
      this.current.set(null);
      const messageKey = added ? 'organizer.note.added' : 'organizer.toast.saved';
      this.toastService.show({ messageKey });
    });
  }

  leave(onLeft: () => void): void {
    this.unsavedChangesService.leave(this.changed(), () => {
      this.current.set(null);
      onLeft();
    });
  }

  async mayLeave(): Promise<boolean> {
    const left = await this.unsavedChangesService.mayLeave(this.changed());
    if (left) {
      this.current.set(null);
    }
    return left;
  }
}
