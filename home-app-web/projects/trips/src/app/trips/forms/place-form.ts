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
import { ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Observable, of, switchMap } from 'rxjs';
import { TripsApiService } from '../data/trips-api.service';
import { Place, Trip } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsDialogService } from '../shared/trips-dialog.service';
import { TripsModal } from '../shared/trips-modal';
import { TripsTextService } from '../shared/trips-text.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { PlaceDraft, PlaceDraftErrors, PlaceDraftService } from './place-draft.service';

interface MyMarks {
  readonly wants: boolean;
  readonly been: boolean;
}

@Component({
  selector: 'app-place-form',
  imports: [A11yModule, TranslocoDirective, TripsModal],
  templateUrl: './place-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class PlaceForm implements OnInit {
  private readonly tripsApiService = inject(TripsApiService);
  private readonly placeDraftService = inject(PlaceDraftService);
  private readonly tripsDialogService = inject(TripsDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly tripsService = inject(TripsService);
  protected readonly tripsTextService = inject(TripsTextService);

  readonly placeId = input<string | null>(null);

  protected readonly draft = signal<PlaceDraft>(this.placeDraftService.empty());
  protected readonly marks = signal<MyMarks>({ wants: false, been: false });
  private readonly saved = signal<PlaceDraft>(this.draft());
  private readonly savedMarks = signal<MyMarks>(this.marks());
  private readonly submitted = signal(false);
  protected readonly days = computed(() => this.tripsService.current()?.days ?? []);
  protected readonly changed = computed(
    () =>
      JSON.stringify(this.draft()) !== JSON.stringify(this.saved()) ||
      JSON.stringify(this.marks()) !== JSON.stringify(this.savedMarks()),
  );
  protected readonly errors = computed<PlaceDraftErrors>(() =>
    this.submitted() ? this.placeDraftService.errorsOf(this.draft()) : {},
  );

  ngOnInit(): void {
    const place = this.place();
    if (place) {
      const draft = this.placeDraftService.draftOf(place);
      const me = this.tripsService.me();
      const mine = place.marks.find((mark) => mark.personId === me);
      const marks = { wants: mine?.wants ?? false, been: mine?.been ?? false };
      this.draft.set(draft);
      this.saved.set(draft);
      this.marks.set(marks);
      this.savedMarks.set(marks);
    }
  }

  protected change(change: Partial<PlaceDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected typed(field: 'name' | 'time' | 'note' | 'link', event: Event): void {
    this.change({ [field]: (event.target as HTMLInputElement).value });
  }

  protected toggle(mark: keyof MyMarks): void {
    this.marks.update((marks) => ({ ...marks, [mark]: !marks[mark] }));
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
    const place = this.place();
    const id = place?.id ?? crypto.randomUUID();
    const saving = (place ? this.changing(place) : this.adding(id, trip)).pipe(
      switchMap((changed) => this.marking(id, changed)),
    );
    this.tripsService.save(saving, () => {
      this.tripsDialogService.close();
      this.toastService.show({ messageKey: place ? 'trips.toast.saved' : 'trips.place.added' });
    });
  }

  protected moveToTrash(): void {
    const place = this.place();
    if (!place) {
      return;
    }
    this.tripsService.save(this.tripsApiService.moveToTrash('PLACE', place.id), () => {
      this.tripsDialogService.close();
      this.toastService.show({
        messageKey: 'trips.place.trashed',
        undo: () =>
          this.tripsService.save(this.tripsApiService.restore('PLACE', place.id), () => undefined),
      });
    });
  }

  private adding(id: string, trip: Trip): Observable<Trip> {
    return this.tripsApiService.putPlace(id, this.placeDraftService.putOf(this.draft(), trip));
  }

  private changing(place: Place): Observable<Trip | null> {
    const patch = this.placeDraftService.patchOf(this.draft(), {
      draft: this.saved(),
      version: place.version,
    });
    const patching =
      Object.keys(patch).length > 1
        ? this.tripsApiService.patchPlace(place.id, patch)
        : of<Trip | null>(null);
    const day = this.draft().day;
    if (day === this.saved().day) {
      return patching;
    }
    return patching.pipe(switchMap((changed) => this.moving(place, { changed, day })));
  }

  private moving(
    place: Place,
    target: { readonly changed: Trip | null; readonly day: string },
  ): Observable<Trip> {
    const trip = target.changed ?? this.tripsService.current();
    const version =
      trip?.places.find((candidate) => candidate.id === place.id)?.version ?? place.version;
    const sameDay = trip?.places.filter((candidate) => (candidate.day ?? '') === target.day) ?? [];
    const sortKey = Math.max(0, ...sameDay.map((candidate) => candidate.sortKey)) + 1;
    return this.tripsApiService.movePlace(place.id, {
      version,
      day: target.day || undefined,
      sortKey,
    });
  }

  private marking(id: string, changed: Trip | null): Observable<Trip | null> {
    const marks = this.marks();
    const saved = this.savedMarks();
    if (marks.wants === saved.wants && marks.been === saved.been) {
      return of<Trip | null>(changed);
    }
    return this.tripsApiService.markPlace(id, marks);
  }

  private place(): Place | null {
    const id = this.placeId();
    return this.tripsService.current()?.places.find((place) => place.id === id) ?? null;
  }
}
