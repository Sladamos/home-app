import { Injectable } from '@angular/core';
import { BloodPressure } from '../data/sport-models';

export interface AverageReading {
  readonly systolic: number;
  readonly diastolic: number;
}

@Injectable({ providedIn: 'root' })
export class BloodPressureStatsService {
  since(readings: readonly BloodPressure[], firstDay: string): readonly BloodPressure[] {
    const kept = readings.filter((reading) => reading.measuredAt.slice(0, 10) >= firstDay);
    return [...kept].sort((first, second) => first.measuredAt.localeCompare(second.measuredAt));
  }

  average(readings: readonly BloodPressure[]): AverageReading | null {
    if (!readings.length) {
      return null;
    }
    const systolic = readings.reduce((total, reading) => total + reading.systolic, 0);
    const diastolic = readings.reduce((total, reading) => total + reading.diastolic, 0);
    return {
      systolic: Math.round(systolic / readings.length),
      diastolic: Math.round(diastolic / readings.length),
    };
  }

  highest(readings: readonly BloodPressure[]): BloodPressure | undefined {
    return readings.reduce<BloodPressure | undefined>(
      (best, reading) =>
        !best ||
        reading.systolic > best.systolic ||
        (reading.systolic === best.systolic && reading.diastolic > best.diastolic)
          ? reading
          : best,
      undefined,
    );
  }
}
