import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { Router } from '@angular/router';
import { DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { TripsApiService } from '../data/trips-api.service';
import { Trip } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsDialogService } from '../shared/trips-dialog.service';
import { TripsModal } from '../shared/trips-modal';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { PAGE_OF_STATUS } from '../trips-layout';
import { TripDraft, TripDraftErrors, TripDraftService } from './trip-draft.service';

@Component({
  selector: 'app-trip-form',
  imports: [A11yModule, DateField, TranslocoDirective, TripsModal],
  templateUrl: './trip-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class TripForm implements OnInit {
  private readonly router = inject(Router);
  private readonly tripsApiService = inject(TripsApiService);
  private readonly tripDraftService = inject(TripDraftService);
  private readonly tripsDialogService = inject(TripsDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly tripsService = inject(TripsService);

  readonly tripId = input<string | null>(null);
  readonly idea = input(false);

  protected readonly draft = signal<TripDraft>(this.tripDraftService.empty(true));
  private readonly saved = signal<TripDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<TripDraftErrors>(() =>
    this.submitted() ? this.tripDraftService.errorsOf(this.draft()) : {},
  );

  ngOnInit(): void {
    const trip = this.trip();
    const draft = trip
      ? this.tripDraftService.draftOf(trip)
      : this.tripDraftService.empty(!this.idea());
    this.draft.set(draft);
    this.saved.set(draft);
  }

  protected change(change: Partial<TripDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected typed(field: 'place' | 'note', event: Event): void {
    this.change({ [field]: (event.target as HTMLInputElement).value });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.tripsDialogService.close());
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    if (Object.keys(this.errors()).length) {
      return;
    }
    const trip = this.trip();
    const id = trip?.id ?? crypto.randomUUID();
    const saving = trip
      ? this.tripsApiService.patchTrip(
          id,
          this.tripDraftService.patchOf(this.draft(), {
            draft: this.saved(),
            version: trip.version,
          }),
        )
      : this.tripsApiService.putTrip(id, this.tripDraftService.putOf(this.draft()));
    this.tripsService.save(saving, () => {
      this.tripsDialogService.close();
      if (!trip) {
        void this.router.navigateByUrl(`/trip/${id}`);
      }
      this.toastService.show({ messageKey: trip ? 'trips.toast.saved' : 'trips.trip.added' });
    });
  }

  protected moveToTrash(): void {
    const trip = this.trip();
    if (!trip) {
      return;
    }
    const moving = this.tripsApiService.moveToTrash('TRIP', trip.id);
    this.tripsService.save(moving, () => {
      this.tripsDialogService.close();
      void this.router.navigateByUrl(`/${PAGE_OF_STATUS[trip.status]}`);
      this.toastService.show({
        messageKey: 'trips.trip.trashed',
        undo: () =>
          this.tripsService.save(this.tripsApiService.restore('TRIP', trip.id), () => undefined),
      });
    });
  }

  private trip(): Trip | null {
    const current = this.tripsService.current();
    return current && current.id === this.tripId() ? current : null;
  }
}
