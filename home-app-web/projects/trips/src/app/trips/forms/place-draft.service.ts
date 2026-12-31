import { Injectable } from '@angular/core';
import { PatchTripPlaceRequest, PutTripPlaceRequest } from '../../api/trips';
import { Place, Trip } from '../data/trips-models';
import { OpenedDraft } from './opened-draft';

export interface PlaceDraft {
  readonly name: string;
  readonly day: string;
  readonly time: string;
  readonly note: string;
  readonly link: string;
}

export interface PlaceDraftErrors {
  readonly name?: string;
  readonly time?: string;
  readonly link?: string;
}

const TIME = /^([01]?\d|2[0-3])[:.]([0-5]\d)$/;
const LINK = /^https?:\/\/\S+$/i;

@Injectable({ providedIn: 'root' })
export class PlaceDraftService {
  empty(): PlaceDraft {
    return { name: '', day: '', time: '', note: '', link: '' };
  }

  draftOf(place: Place): PlaceDraft {
    return {
      name: place.name,
      day: place.day ?? '',
      time: place.time ? place.time.slice(0, 5) : '',
      note: place.note,
      link: place.link,
    };
  }

  errorsOf(draft: PlaceDraft): PlaceDraftErrors {
    const errors: { name?: string; time?: string; link?: string } = {};
    if (!draft.name.trim()) {
      errors.name = 'trips.validation.name';
    } else if (draft.name.trim().length > 120) {
      errors.name = 'trips.validation.tooLong';
    }
    if (draft.time.trim() && !TIME.test(draft.time.trim())) {
      errors.time = 'trips.validation.time';
    }
    if (draft.link.trim() && !LINK.test(draft.link.trim())) {
      errors.link = 'trips.validation.link';
    }
    return errors;
  }

  /** A new place goes at the end of its day. */
  putOf(draft: PlaceDraft, trip: Trip): PutTripPlaceRequest {
    const sameDay = trip.places.filter((place) => (place.day ?? '') === draft.day);
    const last = Math.max(0, ...sameDay.map((place) => place.sortKey));
    return {
      tripId: trip.id,
      name: draft.name.trim(),
      day: draft.day || undefined,
      time: this.timeOf(draft) || undefined,
      note: draft.note.trim(),
      link: draft.link.trim(),
      sortKey: last + 1,
    };
  }

  /** Only what was typed since the form opened, so a change made meanwhile by somebody else stays. */
  patchOf(draft: PlaceDraft, opened: OpenedDraft<PlaceDraft>): PatchTripPlaceRequest {
    const saved = opened.draft;
    const request: { -readonly [K in keyof PatchTripPlaceRequest]: PatchTripPlaceRequest[K] } = {
      version: opened.version,
    };
    if (draft.name.trim() !== saved.name) {
      request.name = draft.name.trim();
    }
    if (this.timeOf(draft) !== saved.time) {
      request.time = this.timeOf(draft);
    }
    if (draft.note.trim() !== saved.note) {
      request.note = draft.note.trim();
    }
    if (draft.link.trim() !== saved.link) {
      request.link = draft.link.trim();
    }
    return request;
  }

  timeOf(draft: PlaceDraft): string {
    const match = TIME.exec(draft.time.trim());
    return match ? `${match[1].padStart(2, '0')}:${match[2]}` : '';
  }
}
