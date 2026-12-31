import { Injectable, computed, inject, signal } from '@angular/core';
import { APP_STORAGE, ToastService } from '@home-app/shell';
import { Observable, Subscription, forkJoin, interval } from 'rxjs';
import { CONFLICT_PROBLEM, isOffline, messageKeyOf } from '../shared/problem-message';
import { TripsApiService } from './trips-api.service';
import {
  Person,
  Seat,
  Trashed,
  Trip,
  TripStatus,
  TripSummary,
  TripsSnapshot,
} from './trips-models';

export type TripsLoading = 'LOADING' | 'READY' | 'FAILED';

const CACHE_KEY = 'home-app-trips-cache';
const POLL_MILLIS = 20_000;

/** Everything the pages show, kept fresh by polling, and kept on this computer to be read offline. */
@Injectable({ providedIn: 'root' })
export class TripsService {
  private readonly tripsApiService = inject(TripsApiService);
  private readonly toastService = inject(ToastService);
  private readonly storage = inject(APP_STORAGE);

  private readonly state = signal<TripsLoading>('LOADING');
  private readonly offline = signal(false);
  private readonly running = signal(false);
  private readonly currentSeat = signal<Seat | null>(null);
  private readonly currentPeople = signal<readonly Person[]>([]);
  private readonly summaries = signal<readonly TripSummary[]>([]);
  private readonly trashed = signal<readonly Trashed[]>([]);
  private readonly details = signal<Readonly<Record<string, Trip>>>({});
  private readonly openId = signal<string | null>(null);
  private polling: Subscription | null = null;

  readonly loading = this.state.asReadonly();
  readonly ready = computed(() => this.loading() === 'READY');
  readonly readOnly = this.offline.asReadonly();
  readonly saving = this.running.asReadonly();
  readonly seat = this.currentSeat.asReadonly();
  readonly people = this.currentPeople.asReadonly();
  readonly trips = this.summaries.asReadonly();
  readonly trash = this.trashed.asReadonly();
  readonly current = computed(() => {
    const id = this.openId();
    return id ? (this.details()[id] ?? null) : null;
  });
  readonly activePeople = computed(() => this.people().filter((person) => person.active));
  readonly me = computed(() => this.seat()?.me ?? 'owner');
  readonly isGuest = computed(() => this.seat()?.side === 'GUEST');

  tripsOf(status: TripStatus): readonly TripSummary[] {
    return this.trips().filter((trip) => trip.status === status);
  }

  load(): void {
    this.state.set('LOADING');
    this.fetchAll(() => this.state.set('FAILED'));
  }

  startPolling(): void {
    this.stopPolling();
    this.polling = interval(POLL_MILLIS).subscribe(() => this.refreshQuietly());
  }

  stopPolling(): void {
    this.polling?.unsubscribe();
    this.polling = null;
  }

  open(id: string | null): void {
    this.openId.set(id);
    if (id) {
      this.fetchTrip(id);
    }
  }

  refreshQuietly(): void {
    if (this.running()) {
      return;
    }
    this.fetchAll(() => undefined);
    const id = this.openId();
    if (id) {
      this.fetchTrip(id);
    }
  }

  personName(
    id: string | null | undefined,
    names: { readonly me: string; readonly owner: string },
  ): string {
    if (!id) {
      return '';
    }
    if (id === this.me()) {
      return names.me;
    }
    const person = this.people().find((candidate) => candidate.id === id);
    if (!person) {
      return '?';
    }
    if (person.name) {
      return person.name;
    }
    return person.owner ? (this.seat()?.hostName ?? names.owner) : '?';
  }

  /** Runs a change of the trips; the answer is the whole changed trip, or nothing for the trash. */
  save(change: Observable<Trip | null | void>, onSaved: (trip: Trip | null) => void): void {
    if (this.running() || this.offline()) {
      return;
    }
    this.running.set(true);
    let changed: Trip | null = null;
    change.subscribe({
      next: (trip) => {
        if (trip) {
          changed = trip;
          this.keep(trip);
        }
      },
      complete: () => {
        this.running.set(false);
        this.fetchAll(() => undefined);
        onSaved(changed);
      },
      error: (problem: unknown) => {
        this.running.set(false);
        this.failed(problem);
      },
    });
  }

  private failed(problem: unknown): void {
    const messageKey = messageKeyOf(problem);
    this.toastService.show({ messageKey });
    if (messageKey === CONFLICT_PROBLEM || isOffline(problem)) {
      this.refreshQuietly();
    }
  }

  private fetchAll(onFailure: () => void): void {
    forkJoin([
      this.tripsApiService.seat(),
      this.tripsApiService.people(),
      this.tripsApiService.trips(),
      this.tripsApiService.trash(),
    ]).subscribe({
      next: ([seat, people, trips, trash]) => {
        this.offline.set(false);
        this.currentSeat.set(seat);
        this.currentPeople.set(people);
        this.summaries.set(trips);
        this.trashed.set(trash);
        this.forgetGone(trips);
        this.state.set('READY');
        this.remember();
      },
      error: (problem: unknown) => {
        if (isOffline(problem) && this.restore()) {
          this.offline.set(true);
          this.state.set('READY');
          return;
        }
        onFailure();
      },
    });
  }

  private fetchTrip(id: string): void {
    this.tripsApiService.trip(id).subscribe({
      next: (trip) => this.keep(trip),
      error: (problem: unknown) => {
        if (isOffline(problem)) {
          this.offline.set(true);
        }
      },
    });
  }

  private keep(trip: Trip): void {
    this.details.update((details) => ({ ...details, [trip.id]: trip }));
    this.remember();
  }

  private forgetGone(trips: readonly TripSummary[]): void {
    const live = new Set(trips.map((trip) => trip.id));
    this.details.update((details) =>
      Object.fromEntries(Object.entries(details).filter(([id]) => live.has(id))),
    );
  }

  private remember(): void {
    const seat = this.currentSeat();
    if (!seat) {
      return;
    }
    const snapshot: TripsSnapshot = {
      seat,
      people: this.currentPeople(),
      trips: this.summaries(),
      trash: this.trashed(),
      details: this.details(),
    };
    try {
      this.storage.setItem(CACHE_KEY, JSON.stringify(snapshot));
    } catch {
      return;
    }
  }

  private restore(): boolean {
    const saved = this.storage.getItem(CACHE_KEY);
    if (!saved) {
      return false;
    }
    try {
      const snapshot = JSON.parse(saved) as TripsSnapshot;
      this.currentSeat.set(snapshot.seat);
      this.currentPeople.set(snapshot.people);
      this.summaries.set(snapshot.trips);
      this.trashed.set(snapshot.trash);
      this.details.set(snapshot.details);
      return true;
    } catch {
      return false;
    }
  }
}
