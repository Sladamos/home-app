import { Injectable } from '@angular/core';
import { PatchTripRequest, PutTripRequest } from '../../api/trips';
import { Trip } from '../data/trips-models';
import { OpenedDraft } from './opened-draft';

export interface TripDraft {
  readonly place: string;
  readonly dated: boolean;
  readonly startsOn: string;
  readonly endsOn: string;
  readonly note: string;
}

export interface TripDraftErrors {
  readonly place?: string;
  readonly startsOn?: string;
  readonly endsOn?: string;
}

const LONGEST_DAYS = 366;

@Injectable({ providedIn: 'root' })
export class TripDraftService {
  empty(dated: boolean): TripDraft {
    return { place: '', dated, startsOn: '', endsOn: '', note: '' };
  }

  draftOf(trip: Trip): TripDraft {
    return {
      place: trip.place,
      dated: !!trip.startsOn,
      startsOn: trip.startsOn ?? '',
      endsOn: trip.endsOn && trip.endsOn !== trip.startsOn ? trip.endsOn : '',
      note: trip.note,
    };
  }

  errorsOf(draft: TripDraft): TripDraftErrors {
    const errors: { place?: string; startsOn?: string; endsOn?: string } = {};
    if (!draft.place.trim()) {
      errors.place = 'trips.validation.place';
    } else if (draft.place.trim().length > 120) {
      errors.place = 'trips.validation.tooLong';
    }
    if (draft.dated && !draft.startsOn) {
      errors.startsOn = 'trips.validation.startsOn';
    }
    if (draft.dated && draft.startsOn && draft.endsOn) {
      const days = this.daysBetween(draft.startsOn, draft.endsOn);
      if (days < 0 || days >= LONGEST_DAYS) {
        errors.endsOn = 'trips.validation.dates';
      }
    }
    return errors;
  }

  putOf(draft: TripDraft): PutTripRequest {
    return {
      place: draft.place.trim(),
      note: draft.note.trim(),
      ...this.datesOf(draft),
    };
  }

  /** Only what was typed since the form opened, so a change made meanwhile by somebody else stays. */
  patchOf(draft: TripDraft, opened: OpenedDraft<TripDraft>): PatchTripRequest {
    const saved = opened.draft;
    const request: { -readonly [K in keyof PatchTripRequest]: PatchTripRequest[K] } = {
      version: opened.version,
    };
    if (draft.place.trim() !== saved.place) {
      request.place = draft.place.trim();
    }
    if (draft.note.trim() !== saved.note) {
      request.note = draft.note.trim();
    }
    const dates = this.datesOf(draft);
    const savedDates = this.datesOf(saved);
    if (JSON.stringify(dates) !== JSON.stringify(savedDates)) {
      request.dates = dates;
    }
    return request;
  }

  private datesOf(draft: TripDraft): { startsOn?: string; endsOn?: string } {
    if (!draft.dated || !draft.startsOn) {
      return {};
    }
    return { startsOn: draft.startsOn, endsOn: draft.endsOn || draft.startsOn };
  }

  private daysBetween(first: string, last: string): number {
    const from = new Date(`${first}T12:00:00`).getTime();
    const to = new Date(`${last}T12:00:00`).getTime();
    return Math.round((to - from) / 86_400_000);
  }
}
