import en from '../../../../public/i18n/en.json';
import pl from '../../../../public/i18n/pl.json';
import { BACKUP_WORKS } from '../backup/finance-backup.service';
import {
  ACCOUNT_TYPES,
  EXPENSE_MARKERS,
  HERO_KINDS_MODES,
  INCOME_SOURCES,
  INCOME_STEP_TYPES,
  LOAN_TYPES,
  OPERATION_TYPES,
  PURPOSES,
} from '../data/finance-models';
import { LIMIT_STATES } from '../limits/limit.service';
import { PERIOD_UNITS, RECENT_MONTHS } from '../period/period.service';
import { MISSING_FIELDS } from '../phone/phone-expense.service';
import { ACCOUNT_ICONS, KIND_ICONS } from './finance-icon';

const LANGUAGES = { pl, en };

const NAMES_BUILT_FROM_VALUES: Readonly<Record<string, readonly string[]>> = {
  'finance.accountType': ACCOUNT_TYPES,
  'finance.accounts': ['everyday', 'savings'],
  'finance.type': OPERATION_TYPES,
  'finance.field': ['from', 'to'],
  'finance.debt.person': LOAN_TYPES,
  'finance.debt.expense': LOAN_TYPES,
  'finance.debt.way': ['LENT.RETURNED', 'LENT.EXPENSE', 'BORROWED.PAID_BACK', 'BORROWED.EXPENSE'],
  'finance.limit.state': LIMIT_STATES,
  'finance.phone.missing': MISSING_FIELDS,
  'finance.stat': ['income', 'spent', 'saved', 'left'],
  'finance.source': INCOME_SOURCES,
  'finance.recurring.steps': INCOME_STEP_TYPES,
  'finance.recurring.steps.add': INCOME_STEP_TYPES,
  'finance.purpose': [...PURPOSES, 'MIXED', 'SAVED', 'LENT', 'UNSPENT'],
  'finance.marker': EXPENSE_MARKERS,
  'finance.shelf': ['ALL', 'EXPENSE', 'INCOME', 'TRANSFER', 'SAVINGS'],
  'finance.backup.working': BACKUP_WORKS,
  'finance.count': ['one', 'few', 'many', 'other'],
  'finance.quick.expenses': ['one', 'few', 'many', 'other'],
  'finance.quick.saved': ['one', 'few', 'many', 'other'],
  'finance.quick.missing': ['amount', 'date', 'title', 'from', 'to', 'kind', 'purpose'],
  'finance.purchase.count': ['one', 'few', 'many', 'other'],
  'finance.heroKinds.mode': HERO_KINDS_MODES,
  'finance.period.unit': PERIOD_UNITS,
  'finance.period.short': ['QUARTER', 'HALF_YEAR'],
  'finance.period.months': RECENT_MONTHS.map(String),
  'finance.icon': [...ACCOUNT_ICONS, ...KIND_ICONS],
};

function textOf(messages: unknown, key: string): unknown {
  return key
    .split('.')
    .reduce<unknown>(
      (node, part) => (node as Record<string, unknown> | undefined)?.[part],
      messages,
    );
}

describe('finance message keys built from values', () => {
  for (const [language, messages] of Object.entries(LANGUAGES)) {
    it(`have a text for every value in ${language}`, () => {
      const missing = Object.entries(NAMES_BUILT_FROM_VALUES)
        .flatMap(([prefix, values]) => values.map((value) => `${prefix}.${value}`))
        .filter((key) => typeof textOf(messages, key) !== 'string');

      expect(missing).toEqual([]);
    });
  }
});
