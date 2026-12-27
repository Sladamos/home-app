import { TestBed } from '@angular/core/testing';
import { Cruise, Swim, Trip, Workout } from '../data/sport-models';
import { OverviewStatsService } from './overview-stats.service';

const TODAY = '2026-12-27';

function swim(id: string, day: string): Swim {
  return {
    id,
    day,
    place: 'Aquapark',
    poolLength: 25,
    distance: 1000,
    durationSeconds: 1500,
    style: 'FRONT_CRAWL',
    note: '',
  };
}

function workout(id: string, day: string): Workout {
  return { id, day, name: 'Push', durationSeconds: null, note: '', exercises: [] };
}

function trip(id: string, day: string, kind: Trip['kind']): Trip {
  return {
    id,
    kind,
    day,
    name: 'Rysy',
    durationSeconds: 3600,
    note: '',
    routeId: null,
    track: {
      id: `${id}-track`,
      distance: 12_000,
      climb: 900,
      descent: 900,
      highest: 2499,
      bounds: { south: 0, west: 0, north: 0, east: 0 },
    },
  };
}

function cruise(id: string, from: string, to: string): Cruise {
  return {
    id,
    name: 'Zatoka',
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
  };
}

describe('OverviewStatsService', () => {
  let overviewStatsService: OverviewStatsService;

  beforeEach(() => {
    overviewStatsService = TestBed.inject(OverviewStatsService);
  });

  it('lists every activity from the newest, with cruises only once they are over', () => {
    const activities = overviewStatsService.activitiesOf(
      {
        swims: [swim('s1', '2026-12-20')],
        workouts: [workout('w1', '2026-12-22')],
        trips: [trip('h1', '2026-12-10', 'HIKE'), trip('r1', '2026-12-26', 'RIDE')],
        cruises: [
          cruise('c1', '2026-08-01', '2026-08-08'),
          cruise('c2', '2027-06-19', '2027-06-26'),
        ],
      },
      TODAY,
    );

    expect(activities.map((activity) => `${activity.kind}:${activity.id}`)).toEqual([
      'RIDE:r1',
      'GYM:w1',
      'SWIM:s1',
      'HIKE:h1',
      'SAIL:c1',
    ]);
    expect(activities[4].day).toBe('2026-08-01');
  });

  it('keeps two activities of one day in the order they were given', () => {
    const activities = overviewStatsService.activitiesOf(
      {
        swims: [swim('s1', TODAY)],
        workouts: [workout('w1', TODAY)],
        trips: [],
        cruises: [],
      },
      TODAY,
    );

    expect(activities.map((activity) => activity.kind)).toEqual(['SWIM', 'GYM']);
  });

  it('lays 18 weeks from Monday to Sunday and hides the days still to come', () => {
    const activities = overviewStatsService.activitiesOf(
      {
        swims: [swim('s1', TODAY), swim('s0', '2026-08-23')],
        workouts: [workout('w1', TODAY)],
        trips: [],
        cruises: [],
      },
      TODAY,
    );

    const days = overviewStatsService.heatOf(activities, TODAY);

    expect(days).toHaveLength(18 * 7);
    expect(days[0].day).toBe('2026-08-24');
    expect(days.at(-1)?.day).toBe(TODAY);
    expect(days.at(-1)?.kinds).toEqual(['SWIM', 'GYM']);
    expect(days.some((day) => day.future)).toBe(false);
    expect(days.flatMap((day) => day.kinds)).toHaveLength(2);

    const midweek = overviewStatsService.heatOf(activities, '2026-12-23');
    expect(midweek.at(-1)?.day).toBe(TODAY);
    expect(midweek.filter((day) => day.future).map((day) => day.day)).toEqual([
      '2026-12-24',
      '2026-12-25',
      '2026-12-26',
      TODAY,
    ]);
  });

  it('counts the sessions of each kind in the last 12 weeks', () => {
    const activities = overviewStatsService.activitiesOf(
      {
        swims: [swim('s1', '2026-12-21'), swim('s2', '2026-12-27'), swim('s3', '2026-09-01')],
        workouts: [workout('w1', '2026-12-14')],
        trips: [trip('h1', '2026-12-22', 'HIKE'), trip('r1', '2026-12-23', 'RIDE')],
        cruises: [],
      },
      TODAY,
    );

    const weeks = overviewStatsService.weeksOf(activities, TODAY);

    expect(weeks).toHaveLength(12);
    expect(weeks[0].start).toBe('2026-10-05');
    expect(weeks.at(-1)).toEqual({ start: '2026-12-21', SWIM: 2, GYM: 0, HIKE: 1, RIDE: 1 });
    expect(weeks.at(-2)).toEqual({ start: '2026-12-14', SWIM: 0, GYM: 1, HIKE: 0, RIDE: 0 });
  });
});
