import { Injectable, inject } from '@angular/core';
import { PatchTripCostRequest, PutTripCostRequest } from '../../api/trips';
import { Cost } from '../data/trips-models';
import { TripsTextService } from '../shared/trips-text.service';
import { OpenedDraft } from './opened-draft';

export interface CostDraft {
  readonly name: string;
  readonly amount: string;
  readonly currency: string;
  readonly rate: string;
  readonly paidBy: string;
}

export interface CostDraftErrors {
  readonly name?: string;
  readonly amount?: string;
  readonly currency?: string;
  readonly rate?: string;
}

export const CURRENCIES = [
  'PLN',
  'EUR',
  'USD',
  'GBP',
  'CHF',
  'CZK',
  'HUF',
  'NOK',
  'SEK',
  'DKK',
  'JPY',
] as const;

const CURRENCY = /^[A-Z]{3}$/;
const RATE = /^\d{1,8}([.,]\d{1,6})?$/;

@Injectable({ providedIn: 'root' })
export class CostDraftService {
  private readonly tripsTextService = inject(TripsTextService);

  empty(): CostDraft {
    return { name: '', amount: '', currency: 'PLN', rate: '', paidBy: '' };
  }

  draftOf(cost: Cost): CostDraft {
    return {
      name: cost.name,
      amount: this.tripsTextService.hundredthsToType(cost.amount),
      currency: cost.currency,
      rate: '',
      paidBy: cost.paidBy ?? '',
    };
  }

  currencyOf(draft: CostDraft): string {
    return draft.currency.trim().toUpperCase();
  }

  errorsOf(draft: CostDraft): CostDraftErrors {
    const errors: { -readonly [K in keyof CostDraftErrors]: string } = {};
    if (!draft.name.trim()) {
      errors.name = 'trips.validation.name';
    }
    const amount = this.tripsTextService.typedHundredths(draft.amount);
    if (amount === null || amount <= 0) {
      errors.amount = 'trips.validation.amount';
    }
    if (!CURRENCY.test(this.currencyOf(draft))) {
      errors.currency = 'trips.validation.currency';
    }
    if (draft.rate.trim() && (!RATE.test(draft.rate.trim()) || this.rateOf(draft) === 0)) {
      errors.rate = 'trips.validation.rate';
    }
    return errors;
  }

  putOf(draft: CostDraft, tripId: string): PutTripCostRequest {
    return {
      tripId,
      name: draft.name.trim(),
      amount: this.tripsTextService.typedHundredths(draft.amount) ?? 0,
      currency: this.currencyOf(draft),
      rate: this.rateOf(draft),
      paidBy: draft.paidBy || undefined,
    };
  }

  /** Only what was typed since the form opened, so a change made meanwhile by somebody else stays. */
  patchOf(draft: CostDraft, opened: OpenedDraft<CostDraft>): PatchTripCostRequest {
    const saved = opened.draft;
    const request: { -readonly [K in keyof PatchTripCostRequest]: PatchTripCostRequest[K] } = {
      version: opened.version,
    };
    if (draft.name.trim() !== saved.name) {
      request.name = draft.name.trim();
    }
    const amount = this.tripsTextService.typedHundredths(draft.amount) ?? 0;
    if (amount !== (this.tripsTextService.typedHundredths(saved.amount) ?? 0)) {
      request.amount = amount;
    }
    if (this.currencyOf(draft) !== this.currencyOf(saved)) {
      request.currency = this.currencyOf(draft);
    }
    const rate = this.rateOf(draft);
    if (rate !== undefined && draft.rate.trim() !== saved.rate.trim()) {
      request.rate = rate;
    }
    if (draft.paidBy !== saved.paidBy) {
      request.paidBy = draft.paidBy;
    }
    return request;
  }

  /** What the cost comes to in grosze with the given rate. */
  groszeOf(draft: CostDraft, rate: number): number | null {
    const amount = this.tripsTextService.typedHundredths(draft.amount);
    return amount === null ? null : Math.round(amount * rate);
  }

  rateOf(draft: CostDraft): number | undefined {
    if (this.currencyOf(draft) === 'PLN' || !RATE.test(draft.rate.trim())) {
      return undefined;
    }
    return Number(draft.rate.trim().replace(',', '.'));
  }
}
