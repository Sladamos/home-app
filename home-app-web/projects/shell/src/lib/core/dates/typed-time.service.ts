import { Injectable } from '@angular/core';

const LAST_HOUR = 23;
const LAST_MINUTE = 59;

@Injectable({ providedIn: 'root' })
export class TypedTimeService {
  read(text: string): string | null {
    const match = /^(\d{1,2})(?:[\s:.]?(\d{2}))?$/.exec(text.trim());
    if (!match) {
      return null;
    }
    const [, hour, minute = '00'] = match;
    const exists = Number(hour) <= LAST_HOUR && Number(minute) <= LAST_MINUTE;
    return exists ? `${hour.padStart(2, '0')}:${minute}` : null;
  }
}
