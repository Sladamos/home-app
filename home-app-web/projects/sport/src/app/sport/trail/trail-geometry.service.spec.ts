import { TestBed } from '@angular/core/testing';
import { TrackPoint } from '../data/sport-models';
import { TrailGeometryService } from './trail-geometry.service';

function point(latitude: number, elevation: number | null): TrackPoint {
  return { latitude, longitude: 19.9, elevation };
}

describe('TrailGeometryService', () => {
  let trailGeometryService: TrailGeometryService;

  beforeEach(() => {
    trailGeometryService = TestBed.inject(TrailGeometryService);
  });

  it('measures the distance along the earth like the server', () => {
    const measures = trailGeometryService.measures([
      { latitude: 50, longitude: 20, elevation: 200 },
      { latitude: 51, longitude: 20, elevation: 200 },
    ]);

    expect(measures.distance).toBe(111195);
  });

  it('counts climb and descent only where both heights are known', () => {
    const measures = trailGeometryService.measures([
      point(49.1, 1000),
      point(49.11, 1200),
      point(49.115, null),
      point(49.12, 1500),
      point(49.13, 1350),
    ]);

    expect(measures).toEqual(expect.objectContaining({ climb: 200, descent: 150, highest: 1500 }));
  });

  it('knows nothing about an empty line', () => {
    expect(trailGeometryService.measures([])).toEqual({
      distance: 0,
      climb: 0,
      descent: 0,
      highest: null,
    });
    expect(trailGeometryService.measures([point(49, null)]).highest).toBeNull();
  });

  it('joins two points with a straight line of short steps ending at the second', () => {
    const from = point(49, 1000);
    const to = point(49.01, 1100);

    const line = trailGeometryService.straightLine(from, to, 200);

    expect(line).toHaveLength(6);
    expect(line[5]).toEqual(to);
    expect(line[0].elevation).toBeNull();
    expect(trailGeometryService.straightLine(from, from, 200)).toEqual([from]);
  });

  it('draws the profile every 50 metres with the end always there', () => {
    const points = [
      point(49, 1000),
      point(49.0001, null),
      point(49.0005, 1050),
      point(49.0006, 1060),
    ];

    const profile = trailGeometryService.profile(points, 50);

    expect(profile.map((mark) => mark.elevation)).toEqual([1000, 1050, 1060]);
    expect(profile[2].kilometres).toBeCloseTo(0.0667, 3);
  });

  it('keeps the first and the last point when sampling a long line', () => {
    const points = Array.from({ length: 1001 }, (_, index) => point(49 + index / 1000, index));

    const sample = trailGeometryService.sample(points, 400);

    expect(sample).toHaveLength(400);
    expect(sample[0]).toBe(points[0]);
    expect(sample[399]).toBe(points[1000]);
    expect(trailGeometryService.sample(points.slice(0, 3), 400)).toHaveLength(3);
  });
});
