import { TestBed } from '@angular/core/testing';
import { ClockService } from '@home-app/shell';
import { PeriodService } from './period.service';

function periodServiceOn(today: string): PeriodService {
  TestBed.configureTestingModule({
    providers: [{ provide: ClockService, useValue: { today: () => today } }],
  });
  return TestBed.inject(PeriodService);
}

describe('recent months of the period service', () => {
  it('counts the current month with the months before it', () => {
    const periodService = periodServiceOn('2026-12-16');

    const recent = periodService.recent(3);

    expect(recent).toEqual({ unit: 'RECENT', from: '2026-10-01', to: '2026-12-31' });
  });

  it('reaches into the previous year', () => {
    const periodService = periodServiceOn('2027-01-05');

    expect(periodService.recent(3)).toEqual({
      unit: 'RECENT',
      from: '2026-11-01',
      to: '2027-01-31',
    });
    expect(periodService.recent(12)).toEqual({
      unit: 'RECENT',
      from: '2026-02-01',
      to: '2027-01-31',
    });
  });

  it('tells how many months a period covers', () => {
    const periodService = periodServiceOn('2026-12-16');

    expect(periodService.monthsOf(periodService.recent(6))).toBe(6);
    expect(periodService.monthsOf(periodService.recent(12))).toBe(12);
  });

  it('moves the recent months back and forth by their own length', () => {
    const periodService = periodServiceOn('2026-12-16');
    periodService.choose(periodService.recent(3));

    periodService.shift(-1);
    expect(periodService.current()).toEqual({
      unit: 'RECENT',
      from: '2026-07-01',
      to: '2026-09-30',
    });
    expect(periodService.hasNext()).toBe(true);

    periodService.shift(1);
    expect(periodService.current()).toEqual(periodService.recent(3));
    expect(periodService.hasNext()).toBe(false);
  });

  it('gives the same number of months before the recent months', () => {
    const periodService = periodServiceOn('2026-02-10');

    const earlier = periodService.before(periodService.recent(6));

    expect(earlier).toEqual({ unit: 'RECENT', from: '2025-03-01', to: '2025-08-31' });
  });

  it('knows whether a period ends with the current month', () => {
    const periodService = periodServiceOn('2026-12-16');

    expect(periodService.endsThisMonth(periodService.recent(3))).toBe(true);
    expect(periodService.endsThisMonth(periodService.before(periodService.recent(3)))).toBe(false);
  });
});
