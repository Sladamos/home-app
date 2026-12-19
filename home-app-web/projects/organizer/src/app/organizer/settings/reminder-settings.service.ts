import { Injectable, inject, linkedSignal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import { EMPTY, Observable, Subject, catchError, concatMap } from 'rxjs';
import { QuietHours, ReminderSettings } from '../data/organizer-models';
import { OrganizerService } from '../data/organizer.service';
import { messageKeyOf } from '../shared/problem-message';

@Injectable({ providedIn: 'root' })
export class ReminderSettingsService {
  private readonly organizerService = inject(OrganizerService);
  private readonly toastService = inject(ToastService);
  private readonly chosen = linkedSignal(() => this.organizerService.settings());
  private readonly changes = new Subject<ReminderSettings>();

  readonly shown = this.chosen.asReadonly();

  constructor() {
    this.changes.pipe(concatMap((settings) => this.saving(settings))).subscribe();
  }

  change(change: Partial<ReminderSettings>): void {
    this.chosen.update((settings) => ({ ...settings, ...change }));
    this.changes.next(this.chosen());
  }

  changeQuietHours(change: Partial<QuietHours>): void {
    this.change({ quietHours: { ...this.chosen().quietHours, ...change } });
  }

  private saving(settings: ReminderSettings): Observable<void> {
    return this.organizerService.saveSettings(settings).pipe(
      catchError((problem: unknown) => {
        this.chosen.set(this.organizerService.settings());
        this.toastService.show({ messageKey: messageKeyOf(problem) });
        return EMPTY;
      }),
    );
  }
}
