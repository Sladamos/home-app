import { TestBed } from '@angular/core/testing';
import { CalendarDayService } from './calendar-day.service';

describe('CalendarDayService', () => {
  let calendarDayService: CalendarDayService;

  beforeEach(() => {
    calendarDayService = TestBed.inject(CalendarDayService);
  });

  it.each([
    ['2026-12-31', { count: 1, unit: 'DAY' }, '2027-01-01'],
    ['2026-12-17', { count: -2, unit: 'WEEK' }, '2026-12-03'],
    ['2026-01-31', { count: 1, unit: 'MONTH' }, '2026-02-28'],
    ['2026-03-31', { count: -1, unit: 'MONTH' }, '2026-02-28'],
    ['2028-02-29', { count: 1, unit: 'YEAR' }, '2029-02-28'],
  ] as const)('moves %s by %o to %s', (day, interval, expected) => {
    expect(calendarDayService.plus(day, interval)).toBe(expected);
  });

  it('counts days between dates also across a change of the clocks', () => {
    expect(calendarDayService.daysBetween('2026-03-28', '2026-03-30')).toBe(2);
    expect(calendarDayService.daysBetween('2026-12-17', '2026-12-15')).toBe(-2);
  });

  it.each([
    ['2026-12-18', '2027-02-17', 1],
    ['2026-12-18', '2027-02-18', 2],
    ['2026-01-31', '2026-02-28', 1],
    ['2026-12-18', '2026-12-18', 0],
  ])('counts whole months from %s to %s', (from, to, expected) => {
    expect(calendarDayService.wholeMonthsBetween(from, to)).toBe(expected);
  });

  it('finds the Sunday that ends the week', () => {
    expect(calendarDayService.sundayOf('2026-12-14')).toBe('2026-12-20');
    expect(calendarDayService.sundayOf('2026-12-20')).toBe('2026-12-20');
  });

  it('shows whole weeks around a month', () => {
    const december = calendarDayService.daysShownWith('2026-12');
    expect(december).toHaveLength(35);
    expect(december[0]).toBe('2026-11-30');
    expect(december.at(-1)).toBe('2027-01-03');

    expect(calendarDayService.daysShownWith('2026-08')).toHaveLength(42);
    expect(calendarDayService.daysShownWith('2027-02')).toHaveLength(28);
  });

  it('knows days that do not exist', () => {
    expect(calendarDayService.existing(2026, 2, 29)).toBeUndefined();
    expect(calendarDayService.existing(2028, 2, 29)).toBe('2028-02-29');
    expect(calendarDayService.existing(2026, 13, 1)).toBeUndefined();
  });

  it('goes to months of other years', () => {
    expect(calendarDayService.shiftMonth('2026-12', 1)).toBe('2027-01');
    expect(calendarDayService.shiftMonth('2026-01', -1)).toBe('2025-12');
  });
});
