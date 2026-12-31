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
import { DateField, ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { TripsApiService } from '../data/trips-api.service';
import { Stay } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsDialogService } from '../shared/trips-dialog.service';
import { TripsModal } from '../shared/trips-modal';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { StayDraft, StayDraftErrors, StayDraftService } from './stay-draft.service';

type StayText = 'name' | 'checkIn' | 'price' | 'address' | 'link' | 'note';

@Component({
  selector: 'app-stay-form',
  imports: [A11yModule, DateField, TranslocoDirective, TripsModal],
  templateUrl: './stay-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class StayForm implements OnInit {
  private readonly tripsApiService = inject(TripsApiService);
  private readonly stayDraftService = inject(StayDraftService);
  private readonly tripsDialogService = inject(TripsDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly tripsService = inject(TripsService);

  readonly stayId = input<string | null>(null);

  protected readonly draft = signal<StayDraft>(this.stayDraftService.empty({}));
  private readonly saved = signal<StayDraft>(this.draft());
  private readonly submitted = signal(false);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<StayDraftErrors>(() =>
    this.submitted() ? this.stayDraftService.errorsOf(this.draft()) : {},
  );

  ngOnInit(): void {
    const stay = this.stay();
    const trip = this.tripsService.current();
    const draft = stay
      ? this.stayDraftService.draftOf(stay)
      : this.stayDraftService.empty({ startsOn: trip?.startsOn, endsOn: trip?.endsOn });
    this.draft.set(draft);
    this.saved.set(draft);
  }

  protected change(change: Partial<StayDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected typed(field: StayText, event: Event): void {
    this.change({ [field]: (event.target as HTMLInputElement).value });
  }

  protected leave(): void {
    this.unsavedChangesService.leave(this.changed(), () => this.tripsDialogService.close());
  }

  protected save(event: Event): void {
    event.preventDefault();
    this.submitted.set(true);
    const trip = this.tripsService.current();
    if (Object.keys(this.errors()).length || !trip) {
      return;
    }
    const stay = this.stay();
    const saving = stay
      ? this.tripsApiService.patchStay(
          stay.id,
          this.stayDraftService.patchOf(this.draft(), {
            draft: this.saved(),
            version: stay.version,
          }),
        )
      : this.tripsApiService.putStay(
          crypto.randomUUID(),
          this.stayDraftService.putOf(this.draft(), trip.id),
        );
    this.tripsService.save(saving, () => {
      this.tripsDialogService.close();
      this.toastService.show({ messageKey: stay ? 'trips.toast.saved' : 'trips.stay.added' });
    });
  }

  protected moveToTrash(): void {
    const stay = this.stay();
    if (!stay) {
      return;
    }
    this.tripsService.save(this.tripsApiService.moveToTrash('STAY', stay.id), () => {
      this.tripsDialogService.close();
      this.toastService.show({
        messageKey: 'trips.stay.trashed',
        undo: () =>
          this.tripsService.save(this.tripsApiService.restore('STAY', stay.id), () => undefined),
      });
    });
  }

  private stay(): Stay | null {
    const id = this.stayId();
    return this.tripsService.current()?.stays.find((stay) => stay.id === id) ?? null;
  }
}
