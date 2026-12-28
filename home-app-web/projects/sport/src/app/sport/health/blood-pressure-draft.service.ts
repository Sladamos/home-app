import { Injectable } from '@angular/core';
import { BloodPressure, BloodPressurePlan } from '../data/sport-models';

const TIME = /^([01]?\d|2[0-3]):([0-5]\d)$/;
const WHOLE_NUMBER = /^\d{1,3}$/;
const SYSTOLIC = { lowest: 50, highest: 300 };
const DIASTOLIC = { lowest: 30, highest: 200 };
const PULSE = { lowest: 25, highest: 250 };

export interface BloodPressureDraft {
  readonly day: string;
  readonly time: string;
  readonly systolic: string;
  readonly diastolic: string;
  readonly pulse: string;
}

export type BloodPressureDraftErrors = Partial<Record<keyof BloodPressureDraft, string>>;

interface Limits {
  readonly lowest: number;
  readonly highest: number;
}

@Injectable({ providedIn: 'root' })
export class BloodPressureDraftService {
  empty(now: Date, day: string): BloodPressureDraft {
    const hours = String(now.getHours()).padStart(2, '0');
    const minutes = String(now.getMinutes()).padStart(2, '0');
    return { day, time: `${hours}:${minutes}`, systolic: '', diastolic: '', pulse: '' };
  }

  draftOf(reading: BloodPressure): BloodPressureDraft {
    return {
      day: reading.measuredAt.slice(0, 10),
      time: reading.measuredAt.slice(11, 16),
      systolic: String(reading.systolic),
      diastolic: String(reading.diastolic),
      pulse: reading.pulse === null ? '' : String(reading.pulse),
    };
  }

  errorsOf(draft: BloodPressureDraft): BloodPressureDraftErrors {
    const errors: Record<string, string> = {};
    if (!draft.day) {
      errors['day'] = 'sport.validation.bloodPressureTime';
    }
    if (!TIME.test(draft.time.trim())) {
      errors['time'] = 'sport.validation.bloodPressureTime';
    }
    const systolic = this.numberOf(draft.systolic, SYSTOLIC);
    if (systolic === null) {
      errors['systolic'] = 'sport.validation.systolic';
    }
    const diastolic = this.numberOf(draft.diastolic, DIASTOLIC);
    if (diastolic === null || (systolic !== null && diastolic >= systolic)) {
      errors['diastolic'] = 'sport.validation.diastolic';
    }
    if (draft.pulse.trim() && this.numberOf(draft.pulse, PULSE) === null) {
      errors['pulse'] = 'sport.validation.pulse';
    }
    return errors;
  }

  planOf(draft: BloodPressureDraft): BloodPressurePlan {
    const [hours, minutes] = draft.time.trim().split(':');
    return {
      measuredAt: `${draft.day}T${hours.padStart(2, '0')}:${minutes}:00`,
      systolic: Number(draft.systolic.trim()),
      diastolic: Number(draft.diastolic.trim()),
      pulse: draft.pulse.trim() ? Number(draft.pulse.trim()) : null,
    };
  }

  private numberOf(text: string, limits: Limits): number | null {
    const typed = text.trim();
    const value = WHOLE_NUMBER.test(typed) ? Number(typed) : 0;
    return value >= limits.lowest && value <= limits.highest ? value : null;
  }
}
