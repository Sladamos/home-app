import { Injectable, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { Observable, finalize } from 'rxjs';
import { messageKeyOf } from './problem-message';

@Injectable({ providedIn: 'root' })
export class OrganizerSavingService {
  private readonly toastService = inject(ToastService);
  private readonly running = signal(false);

  readonly saving = this.running.asReadonly();

  save(change: Observable<unknown>, onSaved: () => void): void {
    if (this.running()) {
      return;
    }
    this.running.set(true);
    change.pipe(finalize(() => this.running.set(false))).subscribe({
      complete: onSaved,
      error: (problem: unknown) => this.toastService.show({ messageKey: messageKeyOf(problem) }),
    });
  }
}
