import { Injectable, computed, inject, signal } from '@angular/core';
import { ToastService } from '@home-app/shell';
import {
  EMPTY,
  Observable,
  Subject,
  catchError,
  concatMap,
  defer,
  filter,
  finalize,
  forkJoin,
  last,
  map,
  of,
  switchMap,
  tap,
  throwError,
} from 'rxjs';
import { OwnFurniture } from '../plan/plan-models';
import { messageKeyOf } from '../shared/problem-message';
import { FlatApiService } from './flat-api.service';
import {
  Flat,
  FlatStatus,
  Purchase,
  Requirement,
  Sharing,
  TrashedFlat,
  VisitAnswer,
} from './flat-models';

export type FlatLoading = 'LOADING' | 'READY' | 'FAILED';

interface FlatContents {
  readonly flats: readonly Flat[];
  readonly trash: readonly TrashedFlat[];
  readonly requirements: readonly Requirement[];
  readonly purchase: Purchase;
  readonly ownFurniture: readonly OwnFurniture[];
}

const NOTHING: FlatContents = {
  flats: [],
  trash: [],
  requirements: [],
  purchase: {
    price: 0,
    contribution: 0,
    saved: 0,
    monthlySaving: 0,
    interest: 0,
    years: 1,
    extraCosts: 0,
    doneSteps: [],
  },
  ownFurniture: [],
};
const NOT_SHARED: Sharing = { state: 'OWN', invitationsAvailable: false, invited: false };

/** Small changes show at once and are kept one after another; a failed one brings back what is really kept. */
@Injectable({ providedIn: 'root' })
export class FlatService {
  private readonly flatApiService = inject(FlatApiService);
  private readonly toastService = inject(ToastService);

  private readonly currentLoading = signal<FlatLoading>('LOADING');
  private readonly contents = signal(NOTHING);
  private readonly currentSharing = signal(NOT_SHARED);
  private readonly waitingChanges = signal(0);
  private readonly changes = new Subject<Observable<unknown>>();
  private newestRead = 0;
  private staleRead = false;

  readonly loading = this.currentLoading.asReadonly();
  readonly ready = computed(() => this.loading() === 'READY');
  readonly sharing = this.currentSharing.asReadonly();
  readonly shared = computed(() => this.sharing().state !== 'OWN' || this.sharing().invited);
  readonly answering = computed(() => this.answers(this.sharing()));
  readonly changing = computed(() => this.waitingChanges() > 0);
  readonly flats = computed(() => this.contents().flats);
  readonly trash = computed(() => this.contents().trash);
  readonly requirements = computed(() => this.contents().requirements);
  readonly purchase = computed(() => this.contents().purchase, {
    equal: (first, second) => JSON.stringify(first) === JSON.stringify(second),
  });
  readonly ownFurniture = computed(() => this.contents().ownFurniture);

  constructor() {
    this.changes.pipe(concatMap((change) => this.kept(change))).subscribe();
  }

  load(): void {
    this.currentLoading.set('LOADING');
    this.reload();
  }

  reload(): void {
    if (this.changing()) {
      this.staleRead = true;
      return;
    }
    this.read().subscribe({
      next: (contents) => {
        this.contents.set(contents);
        this.currentLoading.set('READY');
      },
      error: () => this.failLoading(),
    });
  }

  flatOf(id: string | null): Flat | undefined {
    return this.flats().find((flat) => flat.id === id);
  }

  rate(id: string, stars: number): void {
    this.showFlat(id, (flat) => ({ ratings: { ...flat.ratings, mine: stars } }));
    this.keep(this.flatApiService.rate(id, stars));
  }

  answer(id: string, question: string, answer: VisitAnswer | null): void {
    this.showFlat(id, ({ checks }) => {
      const others = Object.entries(checks).filter(([asked]) => asked !== question);
      return { checks: Object.fromEntries(answer ? [...others, [question, answer]] : others) };
    });
    this.keep(this.flatApiService.answer(id, question, answer));
  }

  changeStatus(id: string, status: FlatStatus): void {
    this.showFlat(id, () => ({ status }));
    this.keep(this.flatApiService.changeFlat(id, { status }));
  }

  changeRequirement(requirement: Requirement): void {
    this.show(({ requirements }) => ({
      requirements: requirements.map((known) =>
        known.criterion === requirement.criterion ? requirement : known,
      ),
    }));
    this.keep(this.flatApiService.saveRequirement(requirement));
  }

  changePurchase(purchase: Purchase): void {
    this.show(() => ({ purchase }));
    this.keep(this.flatApiService.savePurchase(purchase));
  }

  saveOwnFurniture(furniture: OwnFurniture): void {
    this.show(({ ownFurniture }) => ({ ownFurniture: [furniture, ...ownFurniture] }));
    this.keep(this.flatApiService.saveOwnFurniture(furniture));
  }

  removeOwnFurniture(id: string): void {
    this.show(({ ownFurniture }) => ({
      ownFurniture: ownFurniture.filter((furniture) => furniture.id !== id),
    }));
    this.keep(this.flatApiService.removeOwnFurniture(id));
  }

  changeNotes(id: string, notes: string): Observable<unknown> {
    return this.flatApiService
      .changeFlat(id, { notes })
      .pipe(tap(() => this.showFlat(id, () => ({ notes }))));
  }

  markPlanned(id: string, planned: boolean): void {
    this.showFlat(id, () => ({ planned }));
  }

  afterwards(change: Observable<unknown>): Observable<void> {
    return change.pipe(
      last(null, undefined),
      catchError((problem: unknown) => {
        this.reload();
        return throwError(() => problem);
      }),
      switchMap(() => this.readAfterChange()),
      map(() => undefined),
    );
  }

  /** The change itself is already kept, so a failed read must not look like a failed change. */
  private readAfterChange(): Observable<unknown> {
    this.staleRead ||= this.changing();
    return this.read().pipe(
      tap((contents) => this.contents.set(contents)),
      catchError(() => EMPTY),
    );
  }

  private showFlat(id: string, change: (flat: Flat) => Partial<Flat>): void {
    this.show(({ flats }) => ({
      flats: flats.map((flat) => (flat.id === id ? { ...flat, ...change(flat) } : flat)),
    }));
  }

  private show(change: (contents: FlatContents) => Partial<FlatContents>): void {
    this.newestRead += 1;
    this.contents.update((contents) => ({ ...contents, ...change(contents) }));
  }

  private keep(change: Observable<unknown>): void {
    this.waitingChanges.update((waiting) => waiting + 1);
    this.changes.next(change);
  }

  private kept(change: Observable<unknown>): Observable<unknown> {
    return change.pipe(
      catchError((problem: unknown) => {
        this.staleRead = true;
        this.toastService.show({ messageKey: messageKeyOf(problem) });
        return EMPTY;
      }),
      finalize(() => this.finishChange()),
    );
  }

  private finishChange(): void {
    this.waitingChanges.update((waiting) => waiting - 1);
    if (this.staleRead && !this.changing()) {
      this.staleRead = false;
      this.reload();
    }
  }

  private read(): Observable<FlatContents> {
    return defer(() => {
      this.newestRead += 1;
      const read = this.newestRead;
      return this.flatApiService.sharing().pipe(
        tap((sharing) => this.currentSharing.set(sharing)),
        switchMap((sharing) => (this.answers(sharing) ? this.readContents() : of(null))),
        tap((contents) => {
          if (!contents) {
            this.failLoading();
          }
        }),
        filter((contents) => contents !== null),
        filter(() => read === this.newestRead),
      );
    });
  }

  private readContents(): Observable<FlatContents> {
    return forkJoin({
      flats: this.flatApiService.flats(),
      trash: this.flatApiService.trash(),
      requirements: this.flatApiService.requirements(),
      purchase: this.flatApiService.purchase(),
      ownFurniture: this.flatApiService.ownFurniture(),
    });
  }

  private answers({ state }: Sharing): boolean {
    return state === 'OWN' || state === 'CONNECTED';
  }

  private failLoading(): void {
    this.currentLoading.update((loading) => (loading === 'READY' ? 'READY' : 'FAILED'));
  }
}
