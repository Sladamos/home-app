import { Injectable } from '@angular/core';

const NICE_STEPS = [1, 2, 2.5, 5, 10];

export interface ChartRange {
  readonly low: number;
  readonly high: number;
  readonly step: number;
}

@Injectable({ providedIn: 'root' })
export class ChartScaleService {
  rangeOf(values: readonly number[], fromZero: boolean): ChartRange {
    const lowest = fromZero ? 0 : Math.min(...values);
    const highest = Math.max(...values);
    const spread = highest - lowest || Math.abs(highest) || 1;
    const step = this.niceStep(spread / 4);
    const low = Math.floor(lowest / step) * step;
    const high = Math.max(Math.ceil(highest / step) * step, low + step);
    return { low, high, step };
  }

  valuesOf(range: ChartRange): readonly number[] {
    const count = Math.round((range.high - range.low) / range.step);
    return Array.from({ length: count + 1 }, (_, index) => range.low + index * range.step);
  }

  private niceStep(rough: number): number {
    const power = 10 ** Math.floor(Math.log10(rough));
    const nice = NICE_STEPS.find((step) => step * power >= rough) ?? 10;
    return nice * power;
  }
}
