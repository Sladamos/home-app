import { Injectable, signal } from '@angular/core';

export interface ConfirmOption {
  readonly labelKey: string;
  readonly checked: boolean;
}

export interface ConfirmQuestion {
  readonly titleKey: string;
  readonly textKey: string;
  readonly params?: Record<string, string | number>;
  readonly cancelKey: string;
  readonly confirmKey: string;
  readonly danger: boolean;
  readonly option?: ConfirmOption;
  readonly onConfirm: (optionChecked: boolean) => void;
}

@Injectable({ providedIn: 'root' })
export class ConfirmService {
  private readonly asked = signal<ConfirmQuestion | null>(null);

  private readonly checked = signal(false);

  readonly current = this.asked.asReadonly();
  readonly optionChecked = this.checked.asReadonly();

  ask(question: ConfirmQuestion): void {
    this.checked.set(question.option?.checked ?? false);
    this.asked.set(question);
  }

  toggleOption(): void {
    this.checked.update((checked) => !checked);
  }

  confirm(): void {
    const question = this.asked();
    this.asked.set(null);
    question?.onConfirm(this.checked());
  }

  cancel(): void {
    this.asked.set(null);
  }
}
