import { ChangeDetectionStrategy, Component, computed, inject, input } from '@angular/core';
import { TranslocoDirective } from '@jsverse/transloco';
import { Cost, Trip } from '../data/trips-models';
import { TripsService } from '../data/trips.service';
import { TripsDialogService } from '../shared/trips-dialog.service';
import { TripsTextService } from '../shared/trips-text.service';
import { SettlementTextService } from './settlement-text.service';

@Component({
  selector: 'app-costs-tab',
  imports: [TranslocoDirective],
  template: `
    <ng-container *transloco="let t">
      <div class="tiles">
        <div class="tile" data-testid="costs-total">
          <span class="tile-label">{{ t('trips.cost.total') }}</span>
          <strong>{{ tripsTextService.zloty(trip().settlement.totalGrosze) }}</strong>
          @if (trip().settlement.plannedGrosze) {
            <span class="tile-sub">{{
              t('trips.cost.planned', {
                amount: tripsTextService.zloty(trip().settlement.plannedGrosze),
              })
            }}</span>
          }
        </div>
        @for (payer of paid(); track payer.personId) {
          <div class="tile" data-testid="paid-by-person">
            <span class="tile-label">{{ payer.name }}</span>
            <strong>{{ tripsTextService.zloty(payer.grosze) }}</strong>
          </div>
        }
        @if (paid().length > 1) {
          <div class="tile lead" data-testid="settlement">
            <span class="tile-label">{{ t('trips.settlement.title') }}</span>
            <strong class="sum">{{ settlementTextService.difference(trip()) }}</strong>
          </div>
        }
      </div>
      <div class="toolbar">
        <span></span>
        <button
          type="button"
          class="btn primary"
          data-testid="add-cost"
          [disabled]="tripsService.readOnly()"
          (click)="open(null)"
        >
          {{ t('trips.cost.add') }}
        </button>
      </div>
      <div class="rows">
        @for (cost of trip().costs; track cost.id) {
          <button type="button" class="row-card cost" data-testid="cost" (click)="open(cost)">
            <span class="open">
              <b data-testid="cost-name">{{ cost.name }}</b>
              <span class="meta">
                @if (cost.paidBy) {
                  {{ t('trips.cost.paidBy', { who: settlementTextService.name(cost.paidBy) }) }}
                } @else {
                  {{ t('trips.cost.nobodyYet') }}
                }
                @if (cost.currency !== 'PLN') {
                  · {{ tripsTextService.money(cost.amount, cost.currency) }} ×
                  {{ tripsTextService.rate(cost.rate) }}
                }
              </span>
            </span>
            <strong class="price" data-testid="cost-zloty">{{
              tripsTextService.zloty(cost.grosze)
            }}</strong>
          </button>
        } @empty {
          <div class="empty" data-testid="costs-empty">{{ t('trips.cost.empty') }}</div>
        }
      </div>
    </ng-container>
  `,
  changeDetection: ChangeDetectionStrategy.OnPush,
})
export class CostsTab {
  private readonly tripsDialogService = inject(TripsDialogService);
  protected readonly tripsService = inject(TripsService);
  protected readonly tripsTextService = inject(TripsTextService);
  protected readonly settlementTextService = inject(SettlementTextService);

  readonly trip = input.required<Trip>();

  protected readonly paid = computed(() =>
    this.trip()
      .settlement.paid.filter((payer) => payer.grosze > 0)
      .map((payer) => ({ ...payer, name: this.settlementTextService.name(payer.personId) })),
  );

  protected open(cost: Cost | null): void {
    this.tripsDialogService.open({ kind: 'cost', id: cost?.id ?? null });
  }
}
