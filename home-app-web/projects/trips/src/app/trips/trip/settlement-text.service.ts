import { Injectable, inject } from '@angular/core';
import { TranslocoService } from '@jsverse/transloco';
import { Trip } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsTextService } from '../shared/trips-text.service';

/** Says who paid more and by how much, from the side of the person at this HomeApp. */
@Injectable({ providedIn: 'root' })
export class SettlementTextService {
  private readonly tripsService = inject(TripsService);
  private readonly tripsTextService = inject(TripsTextService);
  private readonly translocoService = inject(TranslocoService);

  difference(trip: Trip): string {
    const { leader, leadGrosze, paid } = trip.settlement;
    if (!leader || paid.length < 2) {
      return this.translocoService.translate('trips.settlement.even');
    }
    const amount = this.tripsTextService.zloty(leadGrosze);
    const who = this.subject(leader);
    if (paid.length === 2) {
      return this.translocoService.translate('trips.settlement.more', { who, amount });
    }
    const next = this.subject(paid[1].personId);
    return this.translocoService.translate('trips.settlement.moreThan', { who, amount, next });
  }

  name(personId: string): string {
    return this.tripsService.personName(personId, {
      me: this.translocoService.translate('trips.people.me'),
      owner: this.translocoService.translate('trips.people.owner'),
    });
  }

  private subject(personId: string): string {
    return personId === this.tripsService.me()
      ? this.translocoService.translate('trips.people.you')
      : this.name(personId);
  }
}
