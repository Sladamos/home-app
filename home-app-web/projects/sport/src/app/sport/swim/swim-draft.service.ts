import { Injectable, inject } from '@angular/core';
import { Swim, SwimPlan, SwimStyle } from '../data/sport-models';
import { SportTextService } from '../shared/sport-text.service';

const LONGEST_DISTANCE = 30_000;
const LONGEST_DURATION = 86_400;
const WHOLE_NUMBER = /^\d+$/;
const USUAL_POOL = 25;

export interface SwimDraft {
  readonly day: string;
  readonly place: string;
  readonly poolLength: number | null;
  readonly distance: string;
  readonly time: string;
  readonly style: SwimStyle;
  readonly note: string;
}

export type SwimDraftErrors = Partial<Record<'day' | 'distance' | 'time', string>>;

@Injectable({ providedIn: 'root' })
export class SwimDraftService {
  private readonly sportTextService = inject(SportTextService);

  empty(day: string, last: Swim | undefined): SwimDraft {
    return {
      day,
      place: last?.place ?? '',
      poolLength: last ? last.poolLength : USUAL_POOL,
      distance: '',
      time: '',
      style: last?.style ?? 'FRONT_CRAWL',
      note: '',
    };
  }

  draftOf(swim: Swim): SwimDraft {
    const { day, place, poolLength, style, note } = swim;
    const distance = String(swim.distance);
    const time = this.sportTextService.clock(swim.durationSeconds);
    return { day, place, poolLength, distance, time, style, note };
  }

  errorsOf(draft: SwimDraft): SwimDraftErrors {
    const errors: Record<string, string> = {};
    if (!draft.day) {
      errors['day'] = 'sport.validation.swimDay';
    }
    if (this.distanceOf(draft) === null) {
      errors['distance'] = 'sport.validation.swimDistance';
    }
    if (this.secondsOf(draft) === null) {
      errors['time'] = 'sport.validation.swimDuration';
    }
    return errors;
  }

  planOf(draft: SwimDraft): SwimPlan {
    const { day, poolLength, style } = draft;
    return {
      day,
      place: draft.place.trim(),
      poolLength,
      distance: this.distanceOf(draft) ?? 0,
      durationSeconds: this.secondsOf(draft) ?? 0,
      style,
      note: draft.note.trim(),
    };
  }

  distanceOf(draft: SwimDraft): number | null {
    const typed = draft.distance.trim();
    const distance = WHOLE_NUMBER.test(typed) ? Number(typed) : 0;
    return distance >= 1 && distance <= LONGEST_DISTANCE ? distance : null;
  }

  secondsOf(draft: SwimDraft): number | null {
    const seconds = this.sportTextService.readClock(draft.time);
    return seconds !== null && seconds >= 1 && seconds <= LONGEST_DURATION ? seconds : null;
  }
}
