import { ChangeDetectionStrategy, Component, computed, inject } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute, Router } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { map } from 'rxjs';
import { TripStatus, TripSummary } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsDialogService } from '../shared/trips-dialog.service';
import { TripsTextService } from '../shared/trips-text.service';

@Component({
  selector: 'app-trips-page',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="page-top">
        <h2>{{ t('trips.lists.' + status()) }}</h2>
        @if (status() !== 'PAST') {
          <button
            type="button"
            class="btn primary"
            data-testid="add-trip"
            [disabled]="tripsService.readOnly()"
            (click)="add()"
          >
            {{ status() === 'IDEA' ? t('trips.trip.newIdea') : t('trips.trip.new') }}
          </button>
        }
      </div>
      <div class="trip-grid">
        @for (trip of shown(); track trip.id) {
          <button type="button" class="trip-card" data-testid="trip-card" (click)="openTrip(trip)">
            <span class="trip-when">{{ tripsTextService.when(trip.startsOn, trip.endsOn) }}</span>
            <strong>{{ trip.place }}</strong>
            <span class="meta">
              @if (trip.places) {
                {{ tripsTextService.plural('trips.place.count', trip.places) }}
              } @else {
                {{ t('trips.place.none') }}
              }
              @if (trip.totalGrosze) {
                · {{ tripsTextService.zloty(trip.totalGrosze) }}
              }
            </span>
          </button>
        } @empty {
          <div class="empty" data-testid="trips-empty">
            {{ t('trips.lists.empty.' + status()) }}
          </div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TripsPage {
  private readonly router = inject(Router);
  private readonly tripsDialogService = inject(TripsDialogService);
  protected readonly tripsService = inject(TripsService);
  protected readonly tripsTextService = inject(TripsTextService);

  protected readonly status = toSignal(
    inject(ActivatedRoute).data.pipe(map((data) => data['status'] as TripStatus)),
    { initialValue: 'PLANNED' as TripStatus },
  );

  protected readonly shown = computed(() => {
    const status = this.status();
    const trips = [...this.tripsService.tripsOf(status)];
    if (status === 'PAST') {
      return trips.sort((first, second) =>
        (second.startsOn ?? '').localeCompare(first.startsOn ?? ''),
      );
    }
    if (status === 'IDEA') {
      return trips.sort((first, second) => first.place.localeCompare(second.place));
    }
    return trips;
  });

  protected add(): void {
    this.tripsDialogService.open({ kind: 'trip', id: null, idea: this.status() === 'IDEA' });
  }

  protected openTrip(trip: TripSummary): void {
    void this.router.navigateByUrl(`/trip/${trip.id}`);
  }
}
