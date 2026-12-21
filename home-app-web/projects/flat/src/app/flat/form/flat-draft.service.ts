import { Injectable } from '@angular/core';
import { PutFlatRequest } from '../../api/flat';
import { Amenity, Flat, FlatStatus, Impression } from '../data/flat-models';

export const COST_FIELDS = [
  'rent',
  'administration',
  'utilities',
  'deposit',
  'commission',
] as const;
export const FACT_FIELDS = ['size', 'rooms', 'floor', 'commuteMinutes'] as const;
export const NUMBER_FIELDS = [...COST_FIELDS, ...FACT_FIELDS] as const;
export const TEXT_FIELDS = ['name', 'link', 'contact'] as const;

export type NumberField = (typeof NUMBER_FIELDS)[number];
export type DraftField = NumberField | (typeof TEXT_FIELDS)[number];

export type FlatDraft = Readonly<Record<DraftField, string>> & {
  readonly visitDate: string;
  readonly visitTime: string;
  readonly amenities: readonly Amenity[];
  readonly impressions: Readonly<Record<Impression, number>>;
};

export type DraftProblems = Partial<Record<DraftField, string>>;

const EMPTY_DRAFT: FlatDraft = {
  name: '',
  link: '',
  contact: '',
  rent: '',
  administration: '',
  utilities: '',
  deposit: '',
  commission: '',
  size: '',
  rooms: '',
  floor: '',
  commuteMinutes: '',
  visitDate: '',
  visitTime: '',
  amenities: [],
  impressions: { bright: 3, quiet: 3, kitchen: 3 },
};
const WEB_ADDRESS = /^https?:\/\//i;
const NOON = '12:00';
const DATE_LENGTH = 10;
const TIME_LENGTH = 5;
const WHOLE_AMOUNT = /^\d{1,8}$/;
const NUMBER_FORMATS: Record<NumberField, RegExp> = {
  rent: WHOLE_AMOUNT,
  administration: WHOLE_AMOUNT,
  utilities: WHOLE_AMOUNT,
  deposit: WHOLE_AMOUNT,
  commission: WHOLE_AMOUNT,
  size: /^\d{1,3}([.,]\d{1,2})?$/,
  rooms: /^\d{1,2}$/,
  floor: /^-?\d{1,2}$/,
  commuteMinutes: /^\d{1,3}$/,
};

@Injectable({ providedIn: 'root' })
export class FlatDraftService {
  draftOf(flat: Flat | null): FlatDraft {
    if (!flat) {
      return EMPTY_DRAFT;
    }
    const { name, link, contact, costs, facts, amenities, impressions, visitAt = '' } = flat;
    return {
      name,
      link,
      contact,
      rent: this.amountText(costs.rent),
      administration: this.amountText(costs.administration),
      utilities: this.amountText(costs.utilities),
      deposit: this.amountText(costs.deposit),
      commission: this.amountText(costs.commission),
      size: this.factText(facts.size),
      rooms: this.factText(facts.rooms),
      floor: this.factText(facts.floor),
      commuteMinutes: this.factText(facts.commuteMinutes),
      visitDate: visitAt.slice(0, DATE_LENGTH),
      visitTime: visitAt.slice(DATE_LENGTH + 1, DATE_LENGTH + 1 + TIME_LENGTH),
      amenities,
      impressions,
    };
  }

  problemsOf(draft: FlatDraft): DraftProblems {
    const wrongNumbers = NUMBER_FIELDS.filter((field) => {
      const text = this.compact(draft[field]);
      return text !== '' && !NUMBER_FORMATS[field].test(text);
    });
    return {
      ...(draft.name.trim() ? {} : { name: 'flat.validation.name' }),
      ...Object.fromEntries(wrongNumbers.map((field) => [field, 'flat.form.wrongNumber'])),
    };
  }

  requestOf(draft: FlatDraft, flat: Flat | null): PutFlatRequest {
    const visitAt = draft.visitDate ? `${draft.visitDate}T${draft.visitTime || NOON}:00` : '';
    const facts = FACT_FIELDS.filter((field) => draft[field].trim());
    return {
      name: draft.name.trim(),
      link: this.addressOf(draft.link.trim()),
      contact: draft.contact.trim(),
      notes: flat?.notes ?? '',
      costs: {
        rent: this.numberOf(draft.rent),
        administration: this.numberOf(draft.administration),
        utilities: this.numberOf(draft.utilities),
        deposit: this.numberOf(draft.deposit),
        commission: this.numberOf(draft.commission),
      },
      facts: Object.fromEntries(facts.map((field) => [field, this.numberOf(draft[field])])),
      amenities: [...draft.amenities],
      impressions: { ...draft.impressions },
      status: this.statusOf(visitAt, flat?.status ?? 'NEW'),
      ...(visitAt && { visitAt }),
    };
  }

  private addressOf(link: string): string {
    return link && !WEB_ADDRESS.test(link) ? `https://${link}` : link;
  }

  private statusOf(visitAt: string, status: FlatStatus): FlatStatus {
    if (visitAt) {
      return status === 'NEW' ? 'VISIT' : status;
    }
    return status === 'VISIT' ? 'NEW' : status;
  }

  private numberOf(text: string): number {
    return Number(this.compact(text).replace(',', '.'));
  }

  private compact(text: string): string {
    return text.replace(/\s/g, '');
  }

  private amountText(amount: number): string {
    return amount > 0 ? String(amount) : '';
  }

  private factText(fact: number | undefined): string {
    return fact === undefined ? '' : String(fact).replace('.', ',');
  }
}
