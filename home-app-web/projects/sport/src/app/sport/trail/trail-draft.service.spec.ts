import { TestBed } from '@angular/core/testing';
import { Route, TrackPoint } from '../data/sport-models';
import { TrailDraftService } from './trail-draft.service';

const A: TrackPoint = { latitude: 49.27, longitude: 19.98, elevation: 1010 };
const B: TrackPoint = { latitude: 49.26, longitude: 19.95, elevation: 1400 };
const C: TrackPoint = { latitude: 49.25, longitude: 19.93, elevation: 1894 };

describe('TrailDraftService', () => {
  let trailDraftService: TrailDraftService;

  beforeEach(() => {
    trailDraftService = TestBed.inject(TrailDraftService);
  });

  it('reads the time as hours and minutes or as minutes', () => {
    expect(trailDraftService.readHours('3:15')).toBe(11700);
    expect(trailDraftService.readHours(' 0:01 ')).toBe(60);
    expect(trailDraftService.readHours('90')).toBe(5400);
    expect(trailDraftService.readHours('336:00')).toBe(1_209_600);
    expect(trailDraftService.readHours('336:01')).toBeNull();
    expect(trailDraftService.readHours('3:60')).toBeNull();
    expect(trailDraftService.readHours('0:00')).toBeNull();
    expect(trailDraftService.readHours('3h')).toBeNull();
    expect(trailDraftService.readHours('')).toBeNull();
  });

  it('writes the time back as hours and minutes', () => {
    expect(trailDraftService.hours(11700)).toBe('3:15');
    expect(trailDraftService.hours(5400)).toBe('1:30');
    expect(trailDraftService.hours(59)).toBe('0:01');
    expect(trailDraftService.hours(null)).toBe('');
  });

  it('takes back the whole last part drawn and forgets the ready route', () => {
    const route = { id: 'r1', name: 'Giewont', estimatedSeconds: 14400 } as Route;
    const along = trailDraftService.alongRoute(route, [A, B], '2026-08-14');

    const drawn = trailDraftService.withSegment(along, [B, C]);
    const undone = trailDraftService.withoutLastSegment(drawn);

    expect(along).toEqual(
      expect.objectContaining({ name: 'Giewont', time: '4:00', routeId: 'r1' }),
    );
    expect(trailDraftService.pointsOf(drawn)).toEqual([A, B, B, C]);
    expect(drawn.routeId).toBeNull();
    expect(trailDraftService.pointsOf(undone)).toEqual([A, B]);
    expect(trailDraftService.lastPoint(trailDraftService.cleared(drawn))).toBeNull();
  });

  it('needs a name, a day for a trip, a readable time and a line', () => {
    const empty = trailDraftService.empty('2026-08-14');

    expect(trailDraftService.errorsOf({ ...empty, day: '', time: '3h' }, 'trip')).toEqual({
      name: 'sport.trail.errors.name',
      day: 'sport.trail.errors.day',
      time: 'sport.trail.errors.time',
      track: 'sport.trail.errors.track',
    });
    expect(
      trailDraftService.errorsOf({ ...empty, day: '', name: 'Rysy', segments: [[A, B]] }, 'route'),
    ).toEqual({});
    expect(trailDraftService.errorsOf({ ...empty, name: 'Rysy', segments: [[A]] }, 'trip')).toEqual(
      {
        track: 'sport.trail.errors.track',
      },
    );
  });

  it('turns the draft into what the server takes', () => {
    const draft = {
      ...trailDraftService.empty('2026-08-14'),
      name: ' Rysy ',
      time: '9:30',
      region: ' Tatry ',
      note: ' mgła ',
      segments: [[A, B]],
    };

    expect(trailDraftService.tripPlanOf(draft, 'HIKE')).toEqual({
      kind: 'HIKE',
      name: 'Rysy',
      day: '2026-08-14',
      durationSeconds: 34200,
      note: 'mgła',
      routeId: null,
    });
    expect(trailDraftService.routePlanOf({ ...draft, time: '' }, 'RIDE')).toEqual({
      kind: 'RIDE',
      name: 'Rysy',
      region: 'Tatry',
      estimatedSeconds: null,
      note: 'mgła',
    });
  });
});
