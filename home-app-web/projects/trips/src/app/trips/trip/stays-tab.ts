import { ChangeDetectionStrategy, Component, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Stay, Trip } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsDialogService } from '../shared/trips-dialog.service';
import { TripsTextService } from '../shared/trips-text.service';

@Component({
  selector: 'app-stays-tab',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="toolbar">
        <span></span>
        <button
          type="button"
          class="btn primary"
          data-testid="add-stay"
          [disabled]="tripsService.readOnly()"
          (click)="open(null)"
        >
          {{ t('trips.stay.add') }}
        </button>
      </div>
      <div class="rows">
        @for (stay of trip().stays; track stay.id) {
          <button type="button" class="row-card stay" data-testid="stay" (click)="open(stay)">
            <span class="open">
              <b data-testid="stay-name">{{ stay.name }}</b>
              <span class="meta">
                @if (stay.startsOn) {
                  {{ nights(stay) }}
                }
                @if (stay.checkIn) {
                  · {{ t('trips.stay.checkInAt', { time: tripsTextService.time(stay.checkIn) }) }}
                }
                @if (stay.address) {
                  · {{ stay.address }}
                }
              </span>
              @if (stay.note) {
                <span class="note">{{ stay.note }}</span>
              }
            </span>
            <span class="actions">
              @if (stay.priceGrosze !== undefined) {
                <strong class="price">{{ tripsTextService.zloty(stay.priceGrosze) }}</strong>
              }
              <span class="tag" [class.ok]="stay.booked" data-testid="stay-booked">{{
                stay.booked ? t('trips.stay.booked') : t('trips.stay.notBooked')
              }}</span>
              @if (stay.link) {
                <a
                  class="link"
                  target="_blank"
                  rel="noopener noreferrer"
                  [href]="stay.link"
                  (click)="$event.stopPropagation()"
                  >{{ t('trips.place.link') }}</a
                >
              }
            </span>
          </button>
        } @empty {
          <div class="empty" data-testid="stays-empty">{{ t('trips.stay.empty') }}</div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StaysTab {
  private readonly tripsDialogService = inject(TripsDialogService);
  protected readonly tripsService = inject(TripsService);
  protected readonly tripsTextService = inject(TripsTextService);

  readonly trip = input.required<Trip>();

  protected nights(stay: Stay): string {
    const first = stay.startsOn ?? '';
    const last = stay.endsOn ?? first;
    const nights = Math.max(this.tripsTextService.daysBetween(first, last), 0);
    const range =
      first === last
        ? this.tripsTextService.shortDay(first)
        : `${this.tripsTextService.shortDay(first)} – ${this.tripsTextService.shortDay(last)}`;
    return nights
      ? `${range} · ${this.tripsTextService.plural('trips.stay.nights', nights)}`
      : range;
  }

  protected open(stay: Stay | null): void {
    this.tripsDialogService.open({ kind: 'stay', id: stay?.id ?? null });
  }
}
