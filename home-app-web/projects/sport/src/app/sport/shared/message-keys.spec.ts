import en from '../../../../public/i18n/en.json';
import pl from '../../../../public/i18n/pl.json';
import { BACKUP_WORKS } from '../backup/sport-backup.service';
import { CHESS_TIME_CLASSES, EXERCISE_KINDS, SWIM_STYLES, WEEKDAYS } from '../data/sport-models';
import { HEALTH_RANGES } from '../health/health-range.service';
import { SIDE_PAGES, SIDE_SECTIONS } from '../sport-layout';

const LANGUAGES = { pl, en };
const PLURALS = ['one', 'few', 'many', 'other'];
const TRAIL_TEXTS = [
  'new',
  'edit',
  'added',
  'trashed',
  'trips',
  'follow',
  'speed',
  'doneIt',
  'empty',
];

const NAMES_BUILT_FROM_VALUES: Readonly<Record<string, readonly string[]>> = {
  'sport.side': [...SIDE_PAGES, ...SIDE_SECTIONS, 'overview'],
  'sport.swim.styles': SWIM_STYLES,
  'sport.range': HEALTH_RANGES,
  'sport.backup.working': BACKUP_WORKS,
  'sport.trash.kinds': ['swim', 'workout', 'weight', 'bloodPressure', 'trip', 'route', 'cruise'],
  'sport.sailing.roles': ['CREW', 'WATCH_OFFICER', 'HELMSMAN', 'SKIPPER'],
  'sport.sailing.directions': ['N', 'NE', 'E', 'SE', 'S', 'SW', 'W', 'NW'],
  'sport.sailing.count': PLURALS,
  'sport.chess.timeClasses': CHESS_TIME_CLASSES,
  'sport.chess.colours': ['ALL', 'WHITE', 'BLACK'],
  'sport.chess.played': ['WHITE', 'BLACK'],
  'sport.chess.results': ['WIN', 'DRAW', 'LOSS'],
  'sport.chess.streak.WIN': PLURALS,
  'sport.chess.streak.DRAW': PLURALS,
  'sport.chess.streak.LOSS': PLURALS,
  'sport.chess.gamesInTime': PLURALS,
  'sport.chess.games': PLURALS,
  'sport.chess.read': PLURALS,
  'sport.overview.swimVisits': PLURALS,
  'sport.overview.workouts': PLURALS,
  'sport.overview.hikeUp': PLURALS,
  'sport.overview.rides': PLURALS,
  'sport.overview.workoutMeta': PLURALS,
  'sport.sailing.daysAhead': PLURALS,
  'sport.trail.hike': TRAIL_TEXTS,
  'sport.trail.ride': TRAIL_TEXTS,
  'sport.trail.hike.count': PLURALS,
  'sport.trail.ride.count': PLURALS,
  'sport.trail.counts.trips': PLURALS,
  'sport.trail.counts.routes': PLURALS,
  'sport.gym.kinds': EXERCISE_KINDS,
  'sport.gym.weekdays': WEEKDAYS,
  'sport.gym.weekdaysShort': WEEKDAYS,
  'sport.gym.stats.times': PLURALS,
  'sport.gym.counts.workouts': PLURALS,
  'sport.gym.counts.plans': PLURALS,
  'sport.gym.counts.exercises': PLURALS,
  'sport.trash.left': PLURALS,
  'sport.swim.count': PLURALS,
  'sport.weight.count': PLURALS,
  'sport.bloodPressure.count': PLURALS,
};

function textOf(messages: unknown, key: string): unknown {
  return key
    .split('.')
    .reduce<unknown>(
      (node, part) => (node as Record<string, unknown> | undefined)?.[part],
      messages,
    );
}

describe('sport message keys built from values', () => {
  for (const [language, messages] of Object.entries(LANGUAGES)) {
    it(`have a text for every value in ${language}`, () => {
      const missing = Object.entries(NAMES_BUILT_FROM_VALUES)
        .flatMap(([prefix, values]) => values.map((value) => `${prefix}.${value}`))
        .filter((key) => typeof textOf(messages, key) !== 'string');

      expect(missing).toEqual([]);
    });
  }
});
