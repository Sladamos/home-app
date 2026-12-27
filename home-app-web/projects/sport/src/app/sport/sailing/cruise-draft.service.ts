import { Injectable } from '@angular/core';
import { CrewRole, Cruise, CruisePlan } from '../data/sport-models';

const WHOLE_HOURS = /^\d{1,5}$/;
const MOST_HOURS = 10_000;

export interface CruiseDraft {
  readonly name: string;
  readonly from: string;
  readonly to: string;
  readonly yacht: string;
  readonly role: CrewRole;
  readonly skipper: string;
  readonly crew: string;
  readonly hours: string;
  readonly nightHours: string;
}

export type CruiseDraftErrors = Partial<Record<keyof CruiseDraft, string>>;

@Injectable({ providedIn: 'root' })
export class CruiseDraftService {
  empty(today: string): CruiseDraft {
    return {
      name: '',
      from: today,
      to: '',
      yacht: '',
      role: 'CREW',
      skipper: '',
      crew: '',
      hours: '',
      nightHours: '',
    };
  }

  draftOf(cruise: Cruise): CruiseDraft {
    return {
      name: cruise.name,
      from: cruise.from,
      to: cruise.to,
      yacht: cruise.yacht,
      role: cruise.role,
      skipper: cruise.skipper,
      crew: cruise.crew,
      hours: this.typed(cruise.hours),
      nightHours: this.typed(cruise.nightHours),
    };
  }

  errorsOf(draft: CruiseDraft): CruiseDraftErrors {
    const errors: Record<string, string> = {};
    if (!draft.name.trim()) {
      errors['name'] = 'sport.validation.cruiseName';
    }
    if (!draft.from) {
      errors['from'] = 'sport.validation.cruisePeriod';
    }
    if (draft.from && draft.to && draft.to < draft.from) {
      errors['to'] = 'sport.sailing.errors.endBeforeStart';
    }
    const hours = this.hoursOf(draft.hours);
    const nightHours = this.hoursOf(draft.nightHours);
    if (hours === undefined) {
      errors['hours'] = 'sport.validation.cruiseHours';
    }
    if (nightHours === undefined) {
      errors['nightHours'] = 'sport.validation.cruiseHours';
    } else if (nightHours !== null && nightHours > (hours ?? 0)) {
      errors['nightHours'] = 'sport.validation.cruiseNightHours';
    }
    return errors;
  }

  planOf(draft: CruiseDraft): CruisePlan {
    return {
      name: draft.name.trim(),
      from: draft.from,
      to: draft.to || draft.from,
      yacht: draft.yacht.trim(),
      role: draft.role,
      skipper: draft.skipper.trim(),
      crew: draft.crew.trim(),
      hours: this.hoursOf(draft.hours) ?? null,
      nightHours: this.hoursOf(draft.nightHours) ?? null,
    };
  }

  private hoursOf(text: string): number | null | undefined {
    const typed = text.trim();
    if (!typed) {
      return null;
    }
    const value = WHOLE_HOURS.test(typed) ? Number(typed) : MOST_HOURS + 1;
    return value <= MOST_HOURS ? value : undefined;
  }

  private typed(hours: number | null): string {
    return hours === null ? '' : String(hours);
  }
}
