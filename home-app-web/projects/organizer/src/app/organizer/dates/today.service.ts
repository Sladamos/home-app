import { Injectable, inject, signal } from '@angular/core';
import { ClockService } from '@home-app/shell';

@Injectable({ providedIn: 'root' })
export class TodayService {
  private readonly clockService = inject(ClockService);
  private readonly currentDay = signal(this.clockService.today());

  readonly today = this.currentDay.asReadonly();

  refresh(): boolean {
    const today = this.clockService.today();
    const changed = today !== this.currentDay();
    this.currentDay.set(today);
    return changed;
  }
}
