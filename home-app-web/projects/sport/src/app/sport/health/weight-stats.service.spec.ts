import { TestBed } from '@angular/core/testing';
import { Weight } from '../data/sport-models';
import { WeightStatsService } from './weight-stats.service';

describe('WeightStatsService', () => {
  let weightStatsService: WeightStatsService;
  const weights: readonly Weight[] = [
    { id: 'c', day: '2026-12-20', grams: 84000 },
    { id: 'b', day: '2026-12-15', grams: 85000 },
    { id: 'a', day: '2026-12-01', grams: 86500 },
  ];

  beforeEach(() => {
    weightStatsService = TestBed.inject(WeightStatsService);
  });

  it('keeps the weights of the range from the oldest', () => {
    const since = weightStatsService.since(weights, '2026-12-10');

    expect(since.map(({ id }) => id)).toEqual(['b', 'c']);
    expect(weightStatsService.since(weights, '').map(({ id }) => id)).toEqual(['a', 'b', 'c']);
  });

  it('finds the lightest and the heaviest', () => {
    expect(weightStatsService.lightest(weights)?.id).toBe('c');
    expect(weightStatsService.heaviest(weights)?.id).toBe('a');
    expect(weightStatsService.lightest([])).toBeUndefined();
  });

  it('averages the last seven days of every weight', () => {
    const oldestFirst = weightStatsService.since(weights, '');

    expect(weightStatsService.weekAverages(oldestFirst)).toEqual([86500, 85000, 84500]);
  });

  it('tells the change from the weight before, newest first', () => {
    const oldestFirst = weightStatsService.since(weights, '');

    expect(weightStatsService.changes(oldestFirst)).toEqual([
      { weight: weights[0], change: -1000 },
      { weight: weights[1], change: -1500 },
      { weight: weights[2], change: null },
    ]);
  });
});
