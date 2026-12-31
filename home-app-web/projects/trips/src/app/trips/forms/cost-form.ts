import { A11yModule } from '@angular/cdk/a11y';
import {
  ChangeDetectionStrategy,
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  input,
  signal,
} from '@angular/core';
import { ToastService } from '@home-app/shell';
import { TranslocoDirective } from '@jsverse/transloco';
import { Subject, debounceTime, distinctUntilChanged, of, switchMap, catchError } from 'rxjs';
import { TripsRateView } from '../../api/trips';
import { TripsApiService } from '../data/trips-api.service';
import { Cost } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsDialogService } from '../shared/trips-dialog.service';
import { TripsModal } from '../shared/trips-modal';
import { TripsTextService } from '../shared/trips-text.service';
import { UnsavedChangesService } from '../shared/unsaved-changes.service';
import { SettlementTextService } from '../trip/settlement-text.service';
import { CURRENCIES, CostDraft, CostDraftErrors, CostDraftService } from './cost-draft.service';

type CostText = 'name' | 'amount' | 'currency' | 'rate';
type RateLookup = TripsRateView | 'unknown' | 'unavailable' | null;

@Component({
  selector: 'app-cost-form',
  imports: [A11yModule, TranslocoDirective, TripsModal],
  templateUrl: './cost-form.html',
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CostForm implements OnInit {
  private readonly tripsApiService = inject(TripsApiService);
  private readonly costDraftService = inject(CostDraftService);
  private readonly tripsDialogService = inject(TripsDialogService);
  private readonly unsavedChangesService = inject(UnsavedChangesService);
  private readonly toastService = inject(ToastService);
  protected readonly tripsService = inject(TripsService);
  protected readonly tripsTextService = inject(TripsTextService);
  protected readonly settlementTextService = inject(SettlementTextService);
  protected readonly currencies = CURRENCIES;

  readonly costId = input<string | null>(null);

  protected readonly draft = signal<CostDraft>(this.costDraftService.empty());
  private readonly saved = signal<CostDraft>(this.draft());
  private readonly submitted = signal(false);
  private readonly currencyTyped = new Subject<string>();
  protected readonly lookup = signal<RateLookup>(null);
  protected readonly changed = computed(
    () => JSON.stringify(this.draft()) !== JSON.stringify(this.saved()),
  );
  protected readonly errors = computed<CostDraftErrors>(() =>
    this.submitted() ? this.costDraftService.errorsOf(this.draft()) : {},
  );
  protected readonly foreign = computed(
    () => this.costDraftService.currencyOf(this.draft()) !== 'PLN',
  );
  protected readonly payers = computed(() =>
    this.tripsService.activePeople().map((person) => ({
      id: person.id,
      name: this.settlementTextService.name(person.id),
    })),
  );
  /** The rate the cost will be counted with: a typed one, the saved one, or today's from the bank. */
  protected readonly rate = computed<number | null>(() => {
    const draft = this.draft();
    const typed = this.costDraftService.rateOf(draft);
    if (typed !== undefined) {
      return typed;
    }
    const cost = this.cost();
    if (cost && cost.currency === this.costDraftService.currencyOf(draft)) {
      return cost.rate;
    }
    const lookup = this.lookup();
    return typeof lookup === 'object' && lookup ? lookup.rate : null;
  });
  protected readonly zloty = computed(() => {
    const rate = this.rate();
    const grosze = rate === null ? null : this.costDraftService.groszeOf(this.draft(), rate);
    return grosze === null ? '' : this.tripsTextService.zloty(grosze);
  });

  constructor() {
    const watching = this.currencyTyped
      .pipe(
        debounceTime(300),
        distinctUntilChanged(),
        switchMap((currency) => this.rateOf(currency)),
      )
      .subscribe((lookup) => this.lookup.set(lookup));
    inject(DestroyRef).onDestroy(() => watching.unsubscribe());
  }

  ngOnInit(): void {
    const cost = this.cost();
    if (cost) {
      const draft = this.costDraftService.draftOf(cost);
      this.draft.set(draft);
      this.saved.set(draft);
    }
  }

  protected change(change: Partial<CostDraft>): void {
    this.draft.update((draft) => ({ ...draft, ...change }));
  }

  protected typed(field: CostText, event: Event): void {
    this.change({ [field]: (event.target as HTMLInputElement).value });
    if (field === 'currency') {
      this.currencyTyped.next(this.costDraftService.currencyOf(this.draft()));
    }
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
    const cost = this.cost();
    const saving = cost
      ? this.tripsApiService.patchCost(
          cost.id,
          this.costDraftService.patchOf(this.draft(), {
            draft: this.saved(),
            version: cost.version,
          }),
        )
      : this.tripsApiService.putCost(
          crypto.randomUUID(),
          this.costDraftService.putOf(this.draft(), trip.id),
        );
    this.tripsService.save(saving, () => {
      this.tripsDialogService.close();
      this.toastService.show({ messageKey: cost ? 'trips.toast.saved' : 'trips.cost.added' });
    });
  }

  protected moveToTrash(): void {
    const cost = this.cost();
    if (!cost) {
      return;
    }
    this.tripsService.save(this.tripsApiService.moveToTrash('COST', cost.id), () => {
      this.tripsDialogService.close();
      this.toastService.show({
        messageKey: 'trips.cost.trashed',
        undo: () =>
          this.tripsService.save(this.tripsApiService.restore('COST', cost.id), () => undefined),
      });
    });
  }

  private rateOf(currency: string) {
    if (currency === 'PLN' || !/^[A-Z]{3}$/.test(currency)) {
      return of(null);
    }
    return this.tripsApiService
      .rate(currency)
      .pipe(
        catchError((problem: { error?: { messageKey?: string } }) =>
          of<RateLookup>(
            problem.error?.messageKey === 'trips.rates.unknown' ? 'unknown' : 'unavailable',
          ),
        ),
      );
  }

  private cost(): Cost | null {
    const id = this.costId();
    return this.tripsService.current()?.costs.find((cost) => cost.id === id) ?? null;
  }
}
