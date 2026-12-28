import { TestBed } from '@angular/core/testing';
import { Swim } from '../data/sport-models';
import { SwimStatsService } from './swim-stats.service';

function swim(id: string, day: string, distance: number, durationSeconds: number): Swim {
  const style = id === 'breast' ? 'BREASTSTROKE' : 'FRONT_CRAWL';
  return { id, day, place: 'Basen', poolLength: 25, distance, durationSeconds, style, note: '' };
}

describe('SwimStatsService', () => {
  let swimStatsService: SwimStatsService;
  const swims = [
    swim('newest', '2026-12-24', 1500, 1950),
    swim('breast', '2026-12-20', 2000, 2400),
    swim('oldest', '2025-12-30', 1000, 1500),
  ];

  beforeEach(() => {
    swimStatsService = TestBed.inject(SwimStatsService);
  });

  it('finds the fastest pace and the longest swim', () => {
    expect(swimStatsService.pace(swims[0])).toBe(130);
    expect(swimStatsService.fastest(swims)?.id).toBe('breast');
    expect(swimStatsService.longest(swims)?.id).toBe('breast');
  });

  it('has nothing to show without swims', () => {
    expect(swimStatsService.fastest([])).toBeUndefined();
    expect(swimStatsService.longest([])).toBeUndefined();
    expect(swimStatsService.metres([])).toBe(0);
  });

  it('counts only the swims of the year', () => {
    const thisYear = swimStatsService.ofYear(swims, '2026');

    expect(thisYear.map(({ id }) => id)).toEqual(['newest', 'breast']);
    expect(swimStatsService.metres(thisYear)).toBe(3500);
    expect(swimStatsService.seconds(thisYear)).toBe(4350);
  });

  it('adds up twelve weeks ending with this one', () => {
    const weeks = swimStatsService.weeks(swims, '2026-12-26');

    expect(weeks).toHaveLength(12);
    expect(weeks.at(-1)).toEqual({ weekStart: '2026-12-21', metres: 1500 });
    expect(weeks.at(-2)).toEqual({ weekStart: '2026-12-14', metres: 2000 });
    expect(weeks[0].weekStart).toBe('2026-10-05');
  });

  it('shows the front crawl from the oldest swim', () => {
    const crawl = swimStatsService.frontCrawlOldestFirst(swims);

    expect(crawl.map(({ id }) => id)).toEqual(['oldest', 'newest']);
  });
});
