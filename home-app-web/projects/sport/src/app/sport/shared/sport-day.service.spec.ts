import { TestBed } from '@angular/core/testing';
import { SportDayService } from './sport-day.service';

describe('SportDayService', () => {
  let sportDayService: SportDayService;

  beforeEach(() => {
    sportDayService = TestBed.inject(SportDayService);
  });

  it('moves days across months and years', () => {
    expect(sportDayService.addDays('2026-12-30', 3)).toBe('2027-01-02');
    expect(sportDayService.addDays('2026-03-01', -1)).toBe('2026-02-28');
  });

  it('starts a week on Monday', () => {
    expect(sportDayService.weekStart('2026-12-26')).toBe('2026-12-21');
    expect(sportDayService.weekStart('2026-12-21')).toBe('2026-12-21');
    expect(sportDayService.weekStart('2026-12-27')).toBe('2026-12-21');
  });

  it('counts days over a change of the clock', () => {
    expect(sportDayService.daysBetween('2026-03-28', '2026-03-30')).toBe(2);
    expect(sportDayService.daysBetween('2026-12-26', '2026-12-26')).toBe(0);
  });
});
