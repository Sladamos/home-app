import { Injectable, signal } from '@angular/core';

export interface ConfirmOption {
  readonly id: string;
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
  readonly options?: readonly ConfirmOption[];
  readonly onConfirm: (checkedOptions: ReadonlySet<string>) => void;
  readonly onCancel?: () => void;
}

@Injectable({ providedIn: 'root' })
export class ConfirmService {
  private readonly asked = signal<ConfirmQuestion | null>(null);

  private readonly checked = signal<ReadonlySet<string>>(new Set());

  readonly current = this.asked.asReadonly();
  readonly checkedOptions = this.checked.asReadonly();

  ask(question: ConfirmQuestion): void {
    const checkedAtStart = (question.options ?? []).filter((option) => option.checked);
    this.checked.set(new Set(checkedAtStart.map((option) => option.id)));
    this.asked.set(question);
  }

  toggleOption(id: string): void {
    this.checked.update((checked) => {
      const toggled = new Set(checked);
      if (!toggled.delete(id)) {
        toggled.add(id);
      }
      return toggled;
    });
  }

  confirm(): void {
    const question = this.asked();
    this.asked.set(null);
    question?.onConfirm(this.checked());
  }

  cancel(): void {
    const question = this.asked();
    this.asked.set(null);
    question?.onCancel?.();
  }
}
