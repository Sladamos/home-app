import { ChangeDetectionStrategy, Component, effect, inject, signal } from '@angular/core';
import { toSignal } from '@angular/core/rxjs-interop';
import { ActivatedRoute } from '@angular/router';
import { TranslocoDirective } from '@jsverse/transloco';
import { map } from 'rxjs';
import { TRIP_TABS, Trip, TripTab } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsDialogService } from '../shared/trips-dialog.service';
import { TripsTextService } from '../shared/trips-text.service';
import { CostsTab } from './costs-tab';
import { PlacesTab } from './places-tab';
import { StaysTab } from './stays-tab';

@Component({
  selector: 'app-trip-page',
  imports: [CostsTab, PlacesTab, StaysTab, TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      @if (trip(); as trip) {
        <div class="hero trip-hero" data-testid="trip-hero">
          <div>
            <h2 data-testid="trip-place">{{ trip.place }}</h2>
            <p data-testid="trip-when">{{ tripsTextService.when(trip.startsOn, trip.endsOn) }}</p>
          </div>
          <button
            type="button"
            class="btn"
            data-testid="edit-trip"
            [disabled]="tripsService.readOnly()"
            (click)="edit(trip)"
          >
            {{ t('trips.trip.edit') }}
          </button>
          <div class="hero-stats">
            <div class="hero-stat" data-testid="places-stat">
              <strong>{{ trip.places.length }}</strong>
              <span>{{ placesWord(trip.places.length) }}</span>
            </div>
            <div class="hero-stat" data-testid="costs-stat">
              <strong>{{ tripsTextService.zloty(trip.settlement.totalGrosze) }}</strong>
              <span>{{ t('trips.trip.costsStat') }}</span>
            </div>
          </div>
        </div>
        @if (trip.note) {
          <p class="trip-note" data-testid="trip-note">{{ trip.note }}</p>
        }
        <div class="seg trip-tabs" role="tablist">
          @for (name of tabs; track name) {
            <button
              type="button"
              role="tab"
              [attr.data-testid]="'tab-' + name"
              [attr.aria-selected]="tab() === name"
              [attr.aria-pressed]="tab() === name"
              (click)="tab.set(name)"
            >
              {{ t('trips.tabs.' + name) }} <b>{{ countOf(trip, name) }}</b>
            </button>
          }
        </div>
        @switch (tab()) {
          @case ('places') {
            <app-places-tab [trip]="trip" />
          }
          @case ('stays') {
            <app-stays-tab [trip]="trip" />
          }
          @case ('costs') {
            <app-costs-tab [trip]="trip" />
          }
        }
      } @else {
        <p class="count" role="status">{{ t('trips.loading') }}</p>
      }
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TripPage {
  private readonly tripsDialogService = inject(TripsDialogService);
  protected readonly tripsService = inject(TripsService);
  protected readonly tripsTextService = inject(TripsTextService);
  protected readonly tabs = TRIP_TABS;
  protected readonly tab = signal<TripTab>('places');

  private readonly id = toSignal(
    inject(ActivatedRoute).paramMap.pipe(map((params) => params.get('id'))),
    {
      initialValue: null,
    },
  );

  protected readonly trip = this.tripsService.current;

  constructor() {
    effect(() => {
      this.tab.set('places');
      this.tripsService.open(this.id());
    });
  }

  protected placesWord(count: number): string {
    return this.tripsTextService.plural('trips.trip.placesStat', count);
  }

  protected countOf(trip: Trip, name: TripTab): number {
    return trip[name].length;
  }

  protected edit(trip: Trip): void {
    this.tripsDialogService.open({ kind: 'trip', id: trip.id, idea: !trip.startsOn });
  }
}
