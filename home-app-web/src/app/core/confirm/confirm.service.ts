import { Injectable, signal } from '@angular/core';

export interface ConfirmQuestion {
  readonly titleKey: string;
  readonly textKey: string;
  readonly params?: Record<string, string | number>;
  readonly cancelKey: string;
  readonly confirmKey: string;
  readonly danger: boolean;
  readonly onConfirm: () => void;
}

@Injectable({ providedIn: 'root' })
export class ConfirmService {
  private readonly asked = signal<ConfirmQuestion | null>(null);

  readonly current = this.asked.asReadonly();

  ask(question: ConfirmQuestion): void {
    this.asked.set(question);
  }

  confirm(): void {
    const question = this.asked();
    this.asked.set(null);
    question?.onConfirm();
  }

  cancel(): void {
    this.asked.set(null);
  }
}
