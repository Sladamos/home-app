import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { firstValueFrom } from 'rxjs';
import { PhotoFileService } from '../shared/photo-file.service';
import { messageKeyOf } from '../shared/problem-message';
import { NotePageApiService } from './note-page-api.service';

@Injectable({ providedIn: 'root' })
export class NotePictureService {
  private readonly notePageApiService = inject(NotePageApiService);
  private readonly photoFileService = inject(PhotoFileService);
  private readonly toastService = inject(ToastService);
  private readonly running = signal<readonly Promise<void>[]>([]);

  readonly adding = computed(() => this.running().length > 0);

  add(files: readonly File[], onAdded: (id: string) => void): Promise<void> {
    const adding = this.addAll(files, onAdded);
    this.running.update((running) => [...running, adding]);
    return adding.finally(() =>
      this.running.update((running) => running.filter((other) => other !== adding)),
    );
  }

  async settled(): Promise<void> {
    while (this.adding()) {
      await Promise.all(this.running());
    }
  }

  urlOf(id: string): string {
    return this.notePageApiService.pictureUrl(id);
  }

  private async addAll(files: readonly File[], onAdded: (id: string) => void): Promise<void> {
    for (const file of files) {
      const id = await this.store(file);
      if (id) {
        onAdded(id);
      }
    }
  }

  private async store(file: File): Promise<string> {
    const content = await this.photoFileService.jpegOf(file);
    if (!content) {
      const params = { name: file.name };
      this.toastService.show({ messageKey: 'organizer.equipment.photoUnreadable', params });
      return '';
    }
    const id = crypto.randomUUID();
    try {
      await firstValueFrom(this.notePageApiService.addPicture(id, content));
      return id;
    } catch (problem) {
      this.toastService.show({ messageKey: messageKeyOf(problem) });
      return '';
    }
  }
}
