import { TestBed } from '@angular/core/testing';
import { Cruise } from '../data/sport-models';
import { CruiseStatsService } from './cruise-stats.service';

function cruise(id: string, from: string, to: string, more: Partial<Cruise> = {}): Cruise {
  return {
    id,
    name: id,
    from,
    to,
    yacht: '',
    role: 'CREW',
    skipper: '',
    crew: '',
    hours: null,
    nightHours: null,
    waypoints: [],
    logbook: [],
    ...more,
  };
}

describe('CruiseStatsService', () => {
  let cruiseStatsService: CruiseStatsService;

  beforeEach(() => {
    cruiseStatsService = TestBed.inject(CruiseStatsService);
  });

  it('tells a done cruise from one under way and one ahead', () => {
    expect(
      cruiseStatsService.stateOf(cruise('a', '2026-07-04', '2026-07-10'), '2026-07-11'),
    ).toEqual({
      kind: 'done',
      daysAhead: 0,
    });
    expect(
      cruiseStatsService.stateOf(cruise('a', '2026-07-04', '2026-07-10'), '2026-07-10'),
    ).toEqual({
      kind: 'underWay',
      daysAhead: 0,
    });
    expect(
      cruiseStatsService.stateOf(cruise('a', '2026-07-04', '2026-07-10'), '2026-07-04'),
    ).toEqual({
      kind: 'underWay',
      daysAhead: 0,
    });
    expect(
      cruiseStatsService.stateOf(cruise('a', '2027-06-19', '2027-06-26'), '2026-12-24'),
    ).toEqual({
      kind: 'ahead',
      daysAhead: 177,
    });
  });

  it('sums only done cruises and counts both ends as days on the water', () => {
    const done = cruise('done', '2026-07-04', '2026-07-10', {
      hours: 62,
      nightHours: 14,
      waypoints: [
        { latitude: 54.5, longitude: 18.5, name: 'Gdynia' },
        { latitude: 55.5, longitude: 18.5, name: 'Hel' },
        { latitude: 54.5, longitude: 18.5, name: 'Gdynia' },
      ],
    });
    const other = cruise('other', '2025-08-01', '2025-08-01', {
      hours: null,
      waypoints: [{ latitude: 43.5, longitude: 16.4, name: 'Split' }],
    });
    const ahead = cruise('ahead', '2027-06-19', '2027-06-26', { hours: 100 });

    const summary = cruiseStatsService.summaryOf([ahead, done, other], '2026-12-24');

    expect(summary.cruises).toBe(2);
    expect(summary.miles).toBeCloseTo(120, 0);
    expect(summary.hours).toBe(62);
    expect(summary.nightHours).toBe(14);
    expect(summary.days).toBe(8);
    expect(summary.ports).toBe(3);
  });

  it('chooses the asked cruise, else the nearest ahead, else the newest', () => {
    const old = cruise('old', '2025-08-01', '2025-08-07');
    const near = cruise('near', '2027-01-10', '2027-01-12');
    const far = cruise('far', '2027-06-19', '2027-06-26');
    const list = [far, near, old];

    expect(cruiseStatsService.chosen(list, 'old', '2026-12-24')?.id).toBe('old');
    expect(cruiseStatsService.chosen(list, 'gone', '2026-12-24')?.id).toBe('near');
    expect(cruiseStatsService.chosen([old], null, '2026-12-24')?.id).toBe('old');
    expect(cruiseStatsService.chosen([], null, '2026-12-24')).toBeNull();
  });
});
