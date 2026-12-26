import en from '../../../../public/i18n/en.json';
import pl from '../../../../public/i18n/pl.json';
import { BACKUP_WORKS } from '../backup/sport-backup.service';
import { SWIM_STYLES } from '../data/sport-models';
import { HEALTH_RANGES } from '../health/health-range.service';
import { SIDE_PAGES, SIDE_SECTIONS } from '../sport-layout';

const LANGUAGES = { pl, en };
const PLURALS = ['one', 'few', 'many', 'other'];

const NAMES_BUILT_FROM_VALUES: Readonly<Record<string, readonly string[]>> = {
  'sport.side': [...SIDE_PAGES, ...SIDE_SECTIONS],
  'sport.swim.styles': SWIM_STYLES,
  'sport.range': HEALTH_RANGES,
  'sport.backup.working': BACKUP_WORKS,
  'sport.trash.kinds': ['swim', 'weight', 'bloodPressure'],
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
