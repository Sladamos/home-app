import { Injectable, computed, inject, signal } from '@angular/core';
import { ClockService } from '@home-app/shell';
import { TaskSentenceService } from './task-sentence.service';

@Injectable({ providedIn: 'root' })
export class QuickEntryService {
  private readonly taskSentenceService = inject(TaskSentenceService);
  private readonly clockService = inject(ClockService);
  private readonly written = signal('');

  readonly text = this.written.asReadonly();
  readonly started = computed(() => !!this.written().trim());
  readonly sentence = computed(() => {
    const now = this.clockService.now();
    const hour = String(now.getHours()).padStart(2, '0');
    const minute = String(now.getMinutes()).padStart(2, '0');
    const moment = { day: this.clockService.today(), time: `${hour}:${minute}` };
    return this.taskSentenceService.read(this.written(), moment);
  });

  write(text: string): void {
    this.written.set(text);
  }

  clear(): void {
    this.written.set('');
  }
}
