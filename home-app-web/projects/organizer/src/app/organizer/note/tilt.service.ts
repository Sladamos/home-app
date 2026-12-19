import { Injectable } from '@angular/core';

const TILTS = ['-1.4deg', '0.9deg', '-0.6deg', '1.5deg', '-1deg', '0.5deg'];

@Injectable({ providedIn: 'root' })
export class TiltService {
  of(id: string): string {
    const sum = [...id].reduce((total, letter) => total + letter.charCodeAt(0), 0);
    return TILTS[sum % TILTS.length];
  }
}
