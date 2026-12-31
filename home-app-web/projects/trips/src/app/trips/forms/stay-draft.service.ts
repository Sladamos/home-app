import { Injectable, inject } from '@angular/core';
import { PatchTripStayRequest, PutTripStayRequest } from '../../api/trips';
import { Stay } from '../data/trips-models';
import { TripsTextService } from '../shared/trips-text.service';
import { OpenedDraft } from './opened-draft';

export interface StayDraft {
  readonly name: string;
  readonly startsOn: string;
  readonly endsOn: string;
  readonly checkIn: string;
  readonly price: string;
  readonly booked: boolean;
  readonly address: string;
  readonly link: string;
  readonly note: string;
}

export interface StayDraftErrors {
  readonly name?: string;
  readonly endsOn?: string;
  readonly checkIn?: string;
  readonly price?: string;
  readonly link?: string;
}

const TIME = /^([01]?\d|2[0-3])[:.]([0-5]\d)$/;
const LINK = /^https?:\/\/\S+$/i;
const HIGHEST_GROSZE = 10_000_000_000;

@Injectable({ providedIn: 'root' })
export class StayDraftService {
  private readonly tripsTextService = inject(TripsTextService);

  empty(dates: { readonly startsOn?: string; readonly endsOn?: string }): StayDraft {
    return {
      name: '',
      startsOn: dates.startsOn ?? '',
      endsOn: dates.endsOn ?? '',
      checkIn: '',
      price: '',
      booked: false,
      address: '',
      link: '',
      note: '',
    };
  }

  draftOf(stay: Stay): StayDraft {
    return {
      name: stay.name,
      startsOn: stay.startsOn ?? '',
      endsOn: stay.endsOn ?? '',
      checkIn: stay.checkIn ? stay.checkIn.slice(0, 5) : '',
      price: this.tripsTextService.hundredthsToType(stay.priceGrosze),
      booked: stay.booked,
      address: stay.address,
      link: stay.link,
      note: stay.note,
    };
  }

  errorsOf(draft: StayDraft): StayDraftErrors {
    const errors: { -readonly [K in keyof StayDraftErrors]: string } = {};
    if (!draft.name.trim()) {
      errors.name = 'trips.validation.name';
    }
    if (draft.startsOn && draft.endsOn && draft.endsOn < draft.startsOn) {
      errors.endsOn = 'trips.validation.dates';
    }
    if (draft.checkIn.trim() && !TIME.test(draft.checkIn.trim())) {
      errors.checkIn = 'trips.validation.time';
    }
    if (draft.price.trim()) {
      const grosze = this.tripsTextService.typedHundredths(draft.price);
      if (grosze === null || grosze > HIGHEST_GROSZE) {
        errors.price = 'trips.validation.price';
      }
    }
    if (draft.link.trim() && !LINK.test(draft.link.trim())) {
      errors.link = 'trips.validation.link';
    }
    return errors;
  }

  putOf(draft: StayDraft, tripId: string): PutTripStayRequest {
    return {
      tripId,
      name: draft.name.trim(),
      ...this.datesOf(draft),
      checkIn: this.checkInOf(draft) || undefined,
      priceGrosze: this.groszeOf(draft),
      booked: draft.booked,
      address: draft.address.trim(),
      link: draft.link.trim(),
      note: draft.note.trim(),
    };
  }

  /** Only what was typed since the form opened, so a change made meanwhile by somebody else stays. */
  patchOf(draft: StayDraft, opened: OpenedDraft<StayDraft>): PatchTripStayRequest {
    const saved = opened.draft;
    const request: { -readonly [K in keyof PatchTripStayRequest]: PatchTripStayRequest[K] } = {
      version: opened.version,
    };
    const texts = ['name', 'address', 'link', 'note'] as const;
    for (const field of texts) {
      if (draft[field].trim() !== saved[field]) {
        request[field] = draft[field].trim();
      }
    }
    if (JSON.stringify(this.datesOf(draft)) !== JSON.stringify(this.datesOf(saved))) {
      request.dates = this.datesOf(draft);
    }
    if (this.checkInOf(draft) !== saved.checkIn) {
      request.checkIn = this.checkInOf(draft);
    }
    if (this.groszeOf(draft) !== this.groszeOf(saved)) {
      request.price = { grosze: this.groszeOf(draft) };
    }
    if (draft.booked !== saved.booked) {
      request.booked = draft.booked;
    }
    return request;
  }

  private datesOf(draft: StayDraft): { startsOn?: string; endsOn?: string } {
    if (!draft.startsOn) {
      return {};
    }
    return { startsOn: draft.startsOn, endsOn: draft.endsOn || draft.startsOn };
  }

  private checkInOf(draft: StayDraft): string {
    const match = TIME.exec(draft.checkIn.trim());
    return match ? `${match[1].padStart(2, '0')}:${match[2]}` : '';
  }

  private groszeOf(draft: StayDraft): number | undefined {
    return draft.price.trim()
      ? (this.tripsTextService.typedHundredths(draft.price) ?? undefined)
      : undefined;
  }
}
