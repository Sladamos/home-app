import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { Flat } from '../data/flat-models';
import { FlatService } from '../data/flat.service';
import { messageKeyOf } from '../shared/problem-message';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';

const SAVE_DELAY_MILLIS = 1000;

interface NotesDraft {
  readonly flatId: string;
  readonly text: string;
}

/** Notes are kept by themselves; ones that cannot be kept stay on the screen. */
@Injectable({ providedIn: 'root' })
export class FlatNotesService {
  private readonly flatService = inject(FlatService);
  private readonly toastService = inject(ToastService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);

  private readonly draft = signal<NotesDraft | null>(null);
  private running: Promise<boolean> | null = null;
  private timer: ReturnType<typeof setTimeout> | undefined;

  readonly changed = computed(() => this.draft() !== null);

  textOf({ id, notes }: Flat): string {
    const draft = this.draft();
    return draft?.flatId === id ? draft.text : notes;
  }

  write({ id }: Flat, text: string): void {
    this.draft.set({ flatId: id, text });
    this.schedule();
  }

  saveNow(): Promise<boolean> {
    clearTimeout(this.timer);
    const draft = this.draft();
    if (this.running) {
      return this.running.then((saved) => (saved ? this.saveNow() : false));
    }
    if (!draft) {
      return Promise.resolve(true);
    }
    this.running = new Promise((resolve) => {
      this.flatService.changeNotes(draft.flatId, draft.text).subscribe({
        complete: () => {
          this.running = null;
          this.finish(draft);
          resolve(true);
        },
        error: (problem: unknown) => {
          this.running = null;
          this.toastService.show({ messageKey: messageKeyOf(problem) });
          resolve(false);
        },
      });
    });
    return this.running;
  }

  async mayLeave(): Promise<boolean> {
    if (await this.saveNow()) {
      return true;
    }
    const leaving = await this.unsavedChangesService.mayLeave(true);
    if (leaving) {
      this.draft.set(null);
    }
    return leaving;
  }

  private finish(saved: NotesDraft): void {
    if (this.draft() === saved) {
      this.draft.set(null);
    } else {
      this.schedule();
    }
  }

  private schedule(): void {
    clearTimeout(this.timer);
    this.timer = setTimeout(() => void this.saveNow(), SAVE_DELAY_MILLIS);
  }
}
