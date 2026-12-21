import en from '../../../../public/i18n/en.json';
import pl from '../../../../public/i18n/pl.json';
import { BACKUP_WORKS } from '../backup/flat-backup.service';
import {
  AMENITIES,
  FLAT_STATUSES,
  IMPRESSIONS,
  PURCHASE_STEPS,
  VISIT_ANSWERS,
  VISIT_GROUPS,
  VISIT_QUESTIONS,
} from '../data/flat-models';
import { FLAT_ORDERS } from '../list/flats-page';
import { FURNITURE_GROUPS, FURNITURE_KINDS, OWN_LOOKS } from '../plan/furniture-catalogue';
import { READY_LAYOUTS, ROOM_NAMES } from '../plan/ready-layout.service';
import { SAVE_STATES } from '../plan/plan-editor.service';
import { CRITERIA } from '../score/flat-score.service';

const LANGUAGES = { pl, en };
const PLURALS = ['one', 'few', 'many', 'other'];

const NAMES_BUILT_FROM_VALUES: Readonly<Record<string, readonly string[]>> = {
  'flat.amenity': AMENITIES,
  'flat.backup.working': BACKUP_WORKS,
  'flat.costs': ['rent', 'administration', 'utilities'],
  'flat.count': PLURALS,
  'flat.criterion': CRITERIA,
  'flat.form': [
    'link',
    'contact',
    'rent',
    'administration',
    'utilities',
    'deposit',
    'commission',
    'size',
    'rooms',
    'floor',
    'commuteMinutes',
  ],
  'flat.impression': IMPRESSIONS,
  'flat.limit': ['COST', 'COMMUTE', 'SIZE'],
  'flat.list.orders': FLAT_ORDERS,
  'flat.plan.floor': ['WOOD', 'TILE'],
  'flat.plan.furniture': FURNITURE_KINDS.map(({ kind }) => kind),
  'flat.plan.group': FURNITURE_GROUPS,
  'flat.plan.look': OWN_LOOKS,
  'flat.plan.mode': ['items', 'rooms'],
  'flat.plan.opening': ['DOOR', 'WINDOW'],
  'flat.plan.problem': ['outside', 'inWall', 'blocksDoor', 'overlaps'],
  'flat.plan.ready': READY_LAYOUTS,
  'flat.plan.room': ROOM_NAMES,
  'flat.plan.size': ['width', 'depth', 'height', 'length'],
  'flat.plan.state': SAVE_STATES,
  'flat.plan.tip': ['ROOM', 'DOOR', 'WINDOW', 'SCALE'],
  'flat.plan.tool': ['ROOM', 'DOOR', 'WINDOW', 'SCALE'],
  'flat.plan.view': ['PLAN', 'SCENE', 'WALK'],
  'flat.purchase': [
    'price',
    'contribution',
    'saved',
    'monthlySaving',
    'interest',
    'years',
    'extraCosts',
  ],
  'flat.purchase.steps': PURCHASE_STEPS,
  'flat.purchase.yearCount': PLURALS,
  'flat.sharing.ask': [
    'newCode.title',
    'newCode.text',
    'newCode.ok',
    'takeBack.title',
    'takeBack.text',
    'takeBack.ok',
    'disconnect.title',
    'disconnect.text',
    'disconnect.ok',
  ],
  'flat.sharing.state': ['CONNECTED', 'UNREACHABLE', 'OUTDATED'],
  'flat.side': [
    'searching',
    'flats',
    'compare',
    'requirements',
    'onSite',
    'visits',
    'furnishing',
    'plan',
    'own',
    'purchase',
    'other',
    'trash',
  ],
  'flat.status': FLAT_STATUSES,
  'flat.trash.left': PLURALS,
  'flat.visit.answers': VISIT_ANSWERS,
  'flat.visit.groups': VISIT_GROUPS.map(({ name }) => name),
  'flat.visit.questions': VISIT_QUESTIONS,
};

function textOf(messages: unknown, key: string): unknown {
  return key
    .split('.')
    .reduce<unknown>(
      (node, part) => (node as Record<string, unknown> | undefined)?.[part],
      messages,
    );
}

describe('flat message keys built from values', () => {
  for (const [language, messages] of Object.entries(LANGUAGES)) {
    it(`have a text for every value in ${language}`, () => {
      const missing = Object.entries(NAMES_BUILT_FROM_VALUES)
        .flatMap(([prefix, values]) => values.map((value) => `${prefix}.${value}`))
        .filter((key) => typeof textOf(messages, key) !== 'string');

      expect(missing).toEqual([]);
    });
  }
});
