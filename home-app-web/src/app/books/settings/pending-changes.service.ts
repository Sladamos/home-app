import { Injectable, inject, signal } from '@angular/core';
import { ConfirmService } from '../../core/confirm/confirm.service';

export interface PendingChanges {
  readonly textKey: string;
  readonly backKey: string;
  readonly discard: () => void;
}

@Injectable({ providedIn: 'root' })
export class PendingChangesService {
  private readonly confirmService = inject(ConfirmService);
  private readonly pending = signal<PendingChanges | null>(null);

  readonly hasPending = () => this.pending() !== null;

  mark(changes: PendingChanges | null): void {
    this.pending.set(changes);
  }

  leave(): Promise<boolean> {
    const changes = this.pending();
    if (changes === null) {
      return Promise.resolve(true);
    }
    return new Promise((resolve) =>
      this.confirmService.ask({
        titleKey: 'books.discard.title',
        textKey: changes.textKey,
        cancelKey: changes.backKey,
        confirmKey: 'books.discard.ok',
        danger: true,
        onConfirm: () => {
          this.pending.set(null);
          changes.discard();
          resolve(true);
        },
        onCancel: () => resolve(false),
      }),
    );
  }
}
