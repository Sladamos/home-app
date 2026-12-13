import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { RecurringDateService } from './recurring-date.service';

describe('RecurringDateService', () => {
  let recurringDateService: RecurringDateService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [{ provide: ClockService, useValue: { today: () => '2026-12-13' } }],
    });
    recurringDateService = TestBed.inject(RecurringDateService);
  });

  it.each([
    ['2026-12-13', 13, '2026-12-13'],
    ['2026-12-13', 10, '2027-01-10'],
    ['2026-12-13', 31, '2026-12-31'],
    ['2027-02-01', 31, '2027-02-28'],
  ])('starts since %s on the day %i', (startDate, dayOfMonth, expected) => {
    expect(recurringDateService.firstSince(startDate, { startDate, dayOfMonth })).toBe(expected);
  });

  it.each([
    ['2026-12-14', 14, 0],
    ['2026-12-13', 13, 1],
    ['2026-09-30', 31, 3],
  ])('counts months due from %s', (nextDate, dayOfMonth, expected) => {
    expect(recurringDateService.dueUntilToday(nextDate, dayOfMonth)).toBe(expected);
  });
});
