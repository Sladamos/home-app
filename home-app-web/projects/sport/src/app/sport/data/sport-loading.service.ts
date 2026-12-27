import { Injectable, computed, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import { GymService } from '../gym/gym.service';
import { BloodPressureService } from '../health/blood-pressure.service';
import { WeightService } from '../health/weight.service';
import { SwimService } from '../swim/swim.service';

export type SportLoading = 'LOADING' | 'READY' | 'FAILED';

@Injectable({ providedIn: 'root' })
export class SportLoadingService {
  private readonly swimService = inject(SwimService);
  private readonly weightService = inject(WeightService);
  private readonly bloodPressureService = inject(BloodPressureService);
  private readonly gymService = inject(GymService);
  private readonly state = signal<SportLoading>('LOADING');

  readonly loading = this.state.asReadonly();
  readonly ready = computed(() => this.loading() === 'READY');

  load(): void {
    this.state.set('LOADING');
    const everything = forkJoin([
      this.swimService.refresh(),
      this.weightService.refresh(),
      this.bloodPressureService.refresh(),
      this.gymService.refresh(),
    ]);
    everything.subscribe({
      next: () => this.state.set('READY'),
      error: () => this.state.set('FAILED'),
    });
  }
}
