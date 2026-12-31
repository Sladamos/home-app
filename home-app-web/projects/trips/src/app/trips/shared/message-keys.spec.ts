import en from '../../../../public/i18n/en.json';
import pl from '../../../../public/i18n/pl.json';
import { BACKUP_WORKS } from '../backup/trips-backup.service';
import { TRASH_KINDS, TRIP_STATUSES, TRIP_TABS } from '../data/trips-models';
import { SIDE_PAGES } from '../trips-layout';

const LANGUAGES = { pl, en };
const PLURALS = ['one', 'few', 'many', 'other'];

const NAMES_BUILT_FROM_VALUES: Readonly<Record<string, readonly string[]>> = {
  'trips.side': SIDE_PAGES,
  'trips.lists': TRIP_STATUSES,
  'trips.lists.empty': TRIP_STATUSES,
  'trips.tabs': TRIP_TABS,
  'trips.trash.kinds': TRASH_KINDS,
  'trips.backup.working': BACKUP_WORKS,
  'trips.when.days': PLURALS,
  'trips.place.count': PLURALS,
  'trips.trip.placesStat': PLURALS,
  'trips.stay.nights': PLURALS,
  'trips.trash.left': PLURALS,
  'trips.backup.trips': PLURALS,
};

function textOf(messages: unknown, key: string): unknown {
  return key
    .split('.')
    .reduce<unknown>(
      (node, part) => (node as Record<string, unknown> | undefined)?.[part],
      messages,
    );
}

describe('trips message keys built from values', () => {
  for (const [language, messages] of Object.entries(LANGUAGES)) {
    it(`have a text for every value in ${language}`, () => {
      const missing = Object.entries(NAMES_BUILT_FROM_VALUES)
        .flatMap(([prefix, values]) => values.map((value) => `${prefix}.${value}`))
        .filter((key) => typeof textOf(messages, key) !== 'string');

      expect(missing).toEqual([]);
    });
  }
});
