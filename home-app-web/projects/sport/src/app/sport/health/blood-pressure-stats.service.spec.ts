import { TestBed } from '@angular/core/testing';
import { BloodPressure } from '../data/sport-models';
import { BloodPressureStatsService } from './blood-pressure-stats.service';

function reading(
  id: string,
  measuredAt: string,
  systolic: number,
  diastolic: number,
): BloodPressure {
  return { id, measuredAt, systolic, diastolic, pulse: null };
}

describe('BloodPressureStatsService', () => {
  let bloodPressureStatsService: BloodPressureStatsService;
  const readings = [
    reading('evening', '2026-12-20T21:00:00', 135, 85),
    reading('morning', '2026-12-20T07:30:00', 135, 88),
    reading('old', '2026-11-01T07:30:00', 120, 80),
  ];

  beforeEach(() => {
    bloodPressureStatsService = TestBed.inject(BloodPressureStatsService);
  });

  it('keeps the readings of the range in the order they were taken', () => {
    const since = bloodPressureStatsService.since(readings, '2026-12-20');

    expect(since.map(({ id }) => id)).toEqual(['morning', 'evening']);
  });

  it('averages to whole millimetres', () => {
    expect(bloodPressureStatsService.average(readings)).toEqual({ systolic: 130, diastolic: 84 });
    expect(bloodPressureStatsService.average([])).toBeNull();
  });

  it('finds the highest by the systolic and then the diastolic pressure', () => {
    expect(bloodPressureStatsService.highest(readings)?.id).toBe('morning');
    expect(bloodPressureStatsService.highest([])).toBeUndefined();
  });
});
