import { Injectable } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class ClockService {
  now(): Date {
    return new Date();
  }

  today(): string {
    const now = this.now();
    const month = String(now.getMonth() + 1).padStart(2, '0');
    const day = String(now.getDate()).padStart(2, '0');
    return `${now.getFullYear()}-${month}-${day}`;
  }
}
