import { Injectable } from '@angular/core';
import { CLOCK_UNITS, ClockUnit, Span, SpanUnit } from '../data/organizer-models';

const MINUTES: Readonly<Record<ClockUnit, number>> = { MINUTE: 1, HOUR: 60 };

@Injectable({ providedIn: 'root' })
export class ClockSpanService {
  isClock(span: Span): span is Span<ClockUnit> {
    return this.isClockUnit(span.unit);
  }

  isClockUnit(unit: SpanUnit): unit is ClockUnit {
    return (CLOCK_UNITS as readonly SpanUnit[]).includes(unit);
  }

  minutesOf({ count, unit }: Span<ClockUnit>): number {
    return count * MINUTES[unit];
  }

  spanOf(minutes: number): Span<ClockUnit> {
    return minutes % MINUTES.HOUR === 0
      ? { count: minutes / MINUTES.HOUR, unit: 'HOUR' }
      : { count: minutes, unit: 'MINUTE' };
  }
}
