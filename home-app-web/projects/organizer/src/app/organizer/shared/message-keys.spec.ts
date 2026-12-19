import en from '../../../../public/i18n/en.json';
import pl from '../../../../public/i18n/pl.json';
import { BACKUP_WORKS } from '../backup/organizer-backup.service';
import { DAY_STATS } from '../calendar/calendar-page';
import { PERIOD_UNITS } from '../data/organizer-models';
import { MOVE_SCOPES, QUICK_SHIFTS } from '../dialog/move-form';
import { DRAFT_REMINDERS } from '../dialog/task-draft.service';
import { NOTE_COLOURS } from '../note/note-models';
import { WARRANTY_PERIODS, WARRANTY_REMINDERS } from '../warranty/warranty-draft.service';

const LANGUAGES = { pl, en };
const PLURALS = ['one', 'few', 'many', 'other'];
const PLURALS_OF_UNITS = PERIOD_UNITS.flatMap((unit) =>
  PLURALS.map((plural) => `${unit}.${plural}`),
);

const NAMES_BUILT_FROM_VALUES: Readonly<Record<string, readonly string[]>> = {
  'organizer.side': [
    'tasks',
    'toCheck',
    'history',
    'trash',
    'notes',
    'stickyNotes',
    'warranties',
    'equipment',
  ],
  'organizer.stat': DAY_STATS,
  'organizer.task.recurrences': ['NONE', 'FIXED', 'AFTER_DONE'],
  'organizer.task.reminders': DRAFT_REMINDERS,
  'organizer.move.shift': QUICK_SHIFTS.map((shift) => shift.name),
  'organizer.move.scopes': MOVE_SCOPES,
  'organizer.unit': PLURALS_OF_UNITS,
  'organizer.every': PLURALS_OF_UNITS,
  'organizer.daysAgo': PLURALS,
  'organizer.history.lateBy': PLURALS,
  'organizer.trash.left': PLURALS,
  'organizer.count': PLURALS,
  'organizer.equipment.count': PLURALS,
  'organizer.note.colours': NOTE_COLOURS,
  'organizer.note.count': PLURALS,
  'organizer.warranty.count': PLURALS,
  'organizer.warranty.endsIn': PLURALS,
  'organizer.warranty.periods': WARRANTY_PERIODS,
  'organizer.warranty.reminders': WARRANTY_REMINDERS,
  'organizer.backup.working': BACKUP_WORKS,
};

function textOf(messages: unknown, key: string): unknown {
  return key
    .split('.')
    .reduce<unknown>(
      (node, part) => (node as Record<string, unknown> | undefined)?.[part],
      messages,
    );
}

describe('organizer message keys built from values', () => {
  for (const [language, messages] of Object.entries(LANGUAGES)) {
    it(`have a text for every value in ${language}`, () => {
      const missing = Object.entries(NAMES_BUILT_FROM_VALUES)
        .flatMap(([prefix, values]) => values.map((value) => `${prefix}.${value}`))
        .filter((key) => typeof textOf(messages, key) !== 'string');

      expect(missing).toEqual([]);
    });
  }
});
