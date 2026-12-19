import { Injectable, computed, inject, signal } from '@angular/core';
import { ConfirmService, ToastService } from '@home-app/shell';
import { firstValueFrom } from 'rxjs';
import { messageKeyOf } from '../shared/problem-message';
import { NoteDrawingService } from './drawing/note-drawing.service';
import { NotePageApiService } from './note-page-api.service';
import { NotePageContent, NotePageText } from './note-page-models';
import { NotePageService } from './note-page.service';
import { NotePictureService } from './note-picture.service';

const CHANGED_ELSEWHERE = 'organizer.page.changedElsewhere';
const PAUSE_IN_WRITING_MILLIS = 800;
const RETRY_MILLIS = 5000;

export const WRITING_STATES = ['saved', 'saving', 'retrying', 'refused'] as const;
export type WritingState = (typeof WRITING_STATES)[number];
export type OpeningState = 'CLOSED' | 'OPENING' | 'OPEN' | 'FAILED';

export interface WrittenNotePage extends NotePageContent {
  readonly id: string;
}

export interface NotePageStart {
  readonly id: string;
  readonly document: string;
}

@Injectable({ providedIn: 'root' })
export class NotePageWritingService {
  private readonly notePageApiService = inject(NotePageApiService);
  private readonly notePageService = inject(NotePageService);
  private readonly notePictureService = inject(NotePictureService);
  private readonly noteDrawingService = inject(NoteDrawingService);
  private readonly confirmService = inject(ConfirmService);
  private readonly toastService = inject(ToastService);

  private readonly current = signal<WrittenNotePage | null>(null);
  private readonly stored = signal<NotePageText | null>(null);
  private readonly currentStart = signal<NotePageStart | null>(null);
  private readonly currentOpening = signal<OpeningState>('CLOSED');
  private readonly currentState = signal<WritingState>('saved');
  private timer: ReturnType<typeof setTimeout> | undefined;
  private running: Promise<void> | null = null;
  private opened = 0;

  readonly written = this.current.asReadonly();
  readonly start = this.currentStart.asReadonly();
  readonly opening = this.currentOpening.asReadonly();
  readonly state = this.currentState.asReadonly();
  readonly changed = computed(() => {
    const written = this.current();
    const stored = this.stored();
    const same = written?.title === stored?.title && written?.document === stored?.document;
    return !same || this.notePictureService.adding();
  });

  async open(id: string): Promise<void> {
    this.close();
    const { opened } = this;
    this.currentOpening.set('OPENING');
    try {
      const content = await firstValueFrom(this.notePageApiService.content(id));
      if (opened === this.opened) {
        this.show({ ...content, id });
      }
    } catch {
      if (opened === this.opened) {
        this.currentOpening.set('FAILED');
      }
    }
  }

  close(): void {
    clearTimeout(this.timer);
    this.opened += 1;
    this.running = null;
    this.current.set(null);
    this.stored.set(null);
    this.currentStart.set(null);
    this.currentState.set('saved');
    this.currentOpening.set('CLOSED');
  }

  change(change: Partial<NotePageText>): void {
    this.current.update((written) => written && { ...written, ...change });
    if (this.changed()) {
      this.currentState.set('saving');
      this.saveAfter(PAUSE_IN_WRITING_MILLIS);
    }
  }

  async refresh(): Promise<void> {
    const before = this.current();
    if (!before || this.changed()) {
      return;
    }
    const reading = firstValueFrom(this.notePageApiService.content(before.id));
    const content = await reading.catch(() => null);
    if (content && content.revision !== before.revision && this.current() === before) {
      this.show({ ...content, id: before.id });
    }
  }

  saveNow(): Promise<void> {
    clearTimeout(this.timer);
    this.running ??= this.save().finally(() => (this.running = null));
    return this.running;
  }

  async mayLeave(): Promise<boolean> {
    await this.notePictureService.settled();
    while (this.changed() && this.currentState() === 'saving') {
      await this.saveNow();
    }
    return !this.changed() || this.askToLeave();
  }

  private async save(): Promise<void> {
    const written = this.current();
    const { opened } = this;
    if (!written || !this.changed()) {
      this.currentState.set('saved');
      return;
    }
    const { id, title, document, revision } = written;
    const content = { title: title.trim(), document, revision };
    try {
      await this.noteDrawingService.store(document);
      if (opened !== this.opened) {
        return;
      }
      const saved = await firstValueFrom(this.notePageApiService.write(id, content));
      this.notePageService.rename(id, content.title);
      if (opened === this.opened) {
        this.keepSaved({ title, document }, saved);
      }
    } catch (problem) {
      if (opened === this.opened) {
        this.keepUnsaved(problem);
      }
    }
  }

  private keepSaved(text: NotePageText, revision: number): void {
    this.stored.set(text);
    this.current.update((written) => written && { ...written, revision });
    if (this.changed()) {
      this.currentState.set('saving');
      this.saveAfter(PAUSE_IN_WRITING_MILLIS);
    } else {
      this.currentState.set('saved');
    }
  }

  private keepUnsaved(problem: unknown): void {
    const messageKey = messageKeyOf(problem);
    const { status } = problem as { readonly status?: number };
    if (messageKey === CHANGED_ELSEWHERE) {
      this.currentState.set('refused');
      this.askWhichVersion();
    } else if (!status || status >= 500) {
      this.currentState.set('retrying');
      this.saveAfter(RETRY_MILLIS);
    } else {
      this.currentState.set('refused');
      this.toastService.show({ messageKey });
    }
  }

  private saveAfter(millis: number): void {
    clearTimeout(this.timer);
    this.timer = setTimeout(() => void this.saveNow(), millis);
  }

  private show(content: WrittenNotePage): void {
    const { id, title, document } = content;
    this.current.set(content);
    this.stored.set({ title, document });
    this.currentStart.set({ id, document });
    this.currentState.set('saved');
    this.currentOpening.set('OPEN');
    this.notePageService.rename(id, title);
  }

  private discard(): void {
    const written = this.current();
    const stored = this.stored();
    clearTimeout(this.timer);
    if (written && stored) {
      this.show({ ...written, ...stored });
    }
  }

  private askWhichVersion(): void {
    const id = this.current()?.id ?? '';
    this.confirmService.ask({
      titleKey: 'organizer.page.conflict.title',
      textKey: 'organizer.page.conflict.text',
      cancelKey: 'organizer.page.conflict.keep',
      confirmKey: 'organizer.page.conflict.load',
      danger: true,
      onConfirm: () => void this.open(id),
      onCancel: () => void this.overwrite(id),
    });
  }

  private async overwrite(id: string): Promise<void> {
    try {
      const { revision } = await firstValueFrom(this.notePageApiService.content(id));
      this.current.update((written) => (written?.id === id ? { ...written, revision } : written));
      this.currentState.set('saving');
      await this.saveNow();
    } catch (problem) {
      this.keepUnsaved(problem);
    }
  }

  private askToLeave(): Promise<boolean> {
    return new Promise((resolve) =>
      this.confirmService.ask({
        titleKey: 'organizer.page.leaving.title',
        textKey: 'organizer.page.leaving.text',
        cancelKey: 'organizer.page.leaving.stay',
        confirmKey: 'organizer.page.leaving.leave',
        danger: true,
        onConfirm: () => {
          this.discard();
          resolve(true);
        },
        onCancel: () => resolve(false),
      }),
    );
  }
}
