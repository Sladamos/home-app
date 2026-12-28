import { TestBed } from '@angular/core/testing';
import { Route, Trip } from '../data/sport-models';
import { TrailStatsService } from './trail-stats.service';

function trip(
  id: string,
  day: string,
  distance: number,
  durationSeconds: number | null,
  more: Partial<Trip> = {},
): Trip {
  return {
    id,
    kind: 'HIKE',
    name: id,
    day,
    durationSeconds,
    note: '',
    routeId: null,
    track: {
      id: `track-${id}`,
      distance,
      climb: distance / 10,
      descent: 0,
      highest: null,
      bounds: { south: 0, west: 0, north: 0, east: 0 },
    },
    ...more,
  };
}

describe('TrailStatsService', () => {
  let trailStatsService: TrailStatsService;

  beforeEach(() => {
    trailStatsService = TestBed.inject(TrailStatsService);
  });

  it('sums the year and counts the speed only from trips with a time', () => {
    const trips = [
      trip('a', '2026-08-14', 12000, 3 * 3600),
      trip('b', '2026-07-01', 8000, null),
      trip('c', '2025-12-31', 50000, 3600),
    ];

    const year = trailStatsService.ofYear(trips, '2026');

    expect(year.trips.map((each) => each.id)).toEqual(['a', 'b']);
    expect(year.metres).toBe(20000);
    expect(year.climb).toBe(2000);
    expect(year.seconds).toBe(10800);
    expect(year.speed).toBe(4);
    expect(trailStatsService.ofYear([], '2026').speed).toBeNull();
  });

  it('tells how much of Mount Everest was climbed', () => {
    expect(trailStatsService.everestShare(8849)).toBe(100);
    expect(trailStatsService.everestShare(4424)).toBe(50);
    expect(trailStatsService.everestShare(0)).toBe(0);
  });

  it('finds the highest and the longest trip', () => {
    const low = trip('low', '2026-01-01', 30000, null);
    const high = trip('high', '2026-01-02', 10000, null, {
      track: { ...low.track, highest: 2499, distance: 10000 },
    });

    expect(trailStatsService.highest([low, high])).toBe(high);
    expect(trailStatsService.highest([low])).toBeNull();
    expect(trailStatsService.longest([low, high])).toBe(low);
    expect(trailStatsService.longest([])).toBeNull();
  });

  it('counts how often a ready route was done and when last', () => {
    const route = { id: 'giewont' } as Route;
    const trips = [
      trip('a', '2026-08-14', 1, null, { routeId: 'giewont' }),
      trip('b', '2026-09-01', 1, null, { routeId: 'giewont' }),
      trip('c', '2026-10-01', 1, null),
    ];

    expect(trailStatsService.done(route, trips)).toEqual({ times: 2, lastDay: '2026-09-01' });
    expect(trailStatsService.done(route, [])).toEqual({ times: 0, lastDay: null });
  });

  it('lists the named regions once in order', () => {
    const routes = [
      { region: 'Tatry' },
      { region: '' },
      { region: 'Beskidy' },
      { region: 'Tatry' },
    ] as Route[];

    expect(trailStatsService.regions(routes)).toEqual(['Beskidy', 'Tatry']);
  });
});
