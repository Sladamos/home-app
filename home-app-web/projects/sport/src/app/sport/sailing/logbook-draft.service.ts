import { Injectable } from '@angular/core';
import { LogbookEntry, LogbookPlan, WindDirection } from '../data/sport-models';

const TIME = /^([01]?\d|2[0-3]):([0-5]\d)$/;
const DEGREES = /^\d{1,3}$/;
const FULL_CIRCLE = 360;

export interface LogbookDraft {
  readonly day: string;
  readonly time: string;
  readonly windForce: number;
  readonly windDirection: WindDirection;
  readonly course: string;
  readonly text: string;
}

export type LogbookDraftErrors = Partial<Record<keyof LogbookDraft, string>>;

@Injectable({ providedIn: 'root' })
export class LogbookDraftService {
  empty(day: string): LogbookDraft {
    return { day, time: '12:00', windForce: 3, windDirection: 'W', course: '', text: '' };
  }

  draftOf(entry: LogbookEntry): LogbookDraft {
    return {
      day: entry.at.slice(0, 10),
      time: entry.at.slice(11, 16),
      windForce: entry.windForce,
      windDirection: entry.windDirection,
      course: entry.course === null ? '' : String(entry.course),
      text: entry.text,
    };
  }

  errorsOf(draft: LogbookDraft): LogbookDraftErrors {
    const errors: Record<string, string> = {};
    if (!draft.day) {
      errors['day'] = 'sport.validation.logbookTime';
    }
    if (!TIME.test(draft.time.trim())) {
      errors['time'] = 'sport.validation.logbookTime';
    }
    if (draft.course.trim() && this.courseOf(draft.course) === null) {
      errors['course'] = 'sport.validation.course';
    }
    if (!draft.text.trim()) {
      errors['text'] = 'sport.validation.logbookText';
    }
    return errors;
  }

  planOf(draft: LogbookDraft): LogbookPlan {
    const [hours, minutes] = draft.time.trim().split(':');
    return {
      at: `${draft.day}T${hours.padStart(2, '0')}:${minutes}:00`,
      windForce: draft.windForce,
      windDirection: draft.windDirection,
      course: this.courseOf(draft.course),
      text: draft.text.trim(),
    };
  }

  private courseOf(text: string): number | null {
    const typed = text.trim();
    const value = DEGREES.test(typed) ? Number(typed) : FULL_CIRCLE;
    return value < FULL_CIRCLE ? value : null;
  }
}
