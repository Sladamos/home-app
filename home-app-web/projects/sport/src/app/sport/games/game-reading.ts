import { signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { Observable, Subscription } from 'rxjs';
import { messageKeyOf } from '../shared/problem-message';

export type GameReadingState = 'IDLE' | 'READING' | 'FAILED';

export class GameReading<T> {
  private readonly readRecord = signal<T | null>(null);
  private readonly readingState = signal<GameReadingState>('IDLE');
  private readonly problemKey = signal<string | null>(null);
  private running: Subscription | null = null;

  readonly record = this.readRecord.asReadonly();
  readonly state = this.readingState.asReadonly();
  readonly problem = this.problemKey.asReadonly();

  constructor(private readonly toastService: ToastService) {}

  read(question: Observable<T>): void {
    this.running?.unsubscribe();
    this.readingState.set('READING');
    this.problemKey.set(null);
    this.running = question.subscribe({
      next: (record) => {
        this.readRecord.set(record);
        this.readingState.set('IDLE');
      },
      error: (problem: unknown) => {
        const messageKey = messageKeyOf(problem);
        this.problemKey.set(messageKey);
        this.readingState.set('FAILED');
        this.toastService.show({ messageKey });
      },
    });
  }

  clear(): void {
    this.running?.unsubscribe();
    this.running = null;
    this.readRecord.set(null);
    this.problemKey.set(null);
    this.readingState.set('IDLE');
  }
}
