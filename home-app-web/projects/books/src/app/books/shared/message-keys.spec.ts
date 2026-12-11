import en from '../../../../public/i18n/en.json';
import pl from '../../../../public/i18n/pl.json';
import { SourceResult } from '../../api/books';
import {
  AUTHORSHIPS,
  BINDINGS,
  BOOK_BACKUP_FORMATS,
  BookPart,
  COPY_STATUSES,
  MISSING_DATA,
  PALETTE_COLORS,
  READING_SHELVES,
  READING_STATUSES,
  SERIES_SLOTS,
  SHELF_SORTS,
} from '../data/book-models';
import { BackupWork } from '../backup/book-backup.service';
import { DRAFT_PARTS } from '../dialog/book-draft';
import { LookupField } from '../lookup/lookup-proposal';
import { BookWalkPurpose } from '../walk/book-walk.service';
import { hasPerson } from './book-labels';

const LANGUAGES = { pl, en };

function allOf<T extends string>(values: Record<T, true>): readonly string[] {
  return Object.keys(values);
}

function partsOf(values: readonly string[], ...parts: string[]): readonly string[] {
  return values.flatMap((value) => parts.map((part) => `${value}.${part}`));
}

const COPIES_WITH_PERSON = COPY_STATUSES.filter((status) => hasPerson(status));
const OWN_COPIES = COPY_STATUSES.filter((status) => !hasPerson(status));
const READING_PAGES = ['FINISHED', 'NOT_FINISHED'];
const PLURALS = ['one', 'few', 'many', 'other'];
const LOOKUP_FIELDS = allOf<LookupField>({
  title: true,
  volume: true,
  authors: true,
  publisher: true,
  publicationYear: true,
  publicationDate: true,
  pages: true,
  language: true,
  binding: true,
  series: true,
  description: true,
});
const SOURCES = allOf<NonNullable<SourceResult['source']>>({
  E_ISBN: true,
  NATIONAL_LIBRARY: true,
  LIBRARY_OF_CONGRESS: true,
  WIKIDATA: true,
  OPEN_LIBRARY: true,
});
const SOURCE_STATUSES = allOf<NonNullable<SourceResult['status']>>({
  FOUND: true,
  NOT_FOUND: true,
  FAILED: true,
});
const BACKUP_WORKS = allOf<BackupWork>({ downloading: true, checking: true, restoring: true });
const WALKS = allOf<BookWalkPurpose['kind']>({ series: true, loaded: true, missingData: true });
const BACKUP_PARTS = allOf<BookPart>({
  TITLE: true,
  AUTHORS: true,
  GENRES: true,
  SERIES: true,
  PLACE_IN_SERIES: true,
  VOLUME: true,
  PUBLISHER: true,
  PUBLICATION_DATE: true,
  PAGE_COUNT: true,
  BINDING: true,
  LANGUAGE: true,
  ISBN: true,
  COVER_COLOR: true,
  FILM_COVER: true,
  RATING: true,
  FAVORITE: true,
  COPY: true,
  COPY_SINCE: true,
  READING: true,
  READ_ON: true,
  DESCRIPTION: true,
  TRASH: true,
});

const NAMES_BUILT_FROM_VALUES: Readonly<Record<string, readonly string[]>> = {
  'books.change': DRAFT_PARTS,
  'books.color': PALETTE_COLORS,
  'books.binding': BINDINGS,
  'books.sort': SHELF_SORTS,
  'books.shelf': ['ALL', ...COPY_STATUSES],
  'books.side.reading': READING_PAGES,
  'books.card': COPIES_WITH_PERSON,
  'books.copy.person': COPIES_WITH_PERSON,
  'books.copy.since': COPIES_WITH_PERSON,
  'books.copy.summary': partsOf(OWN_COPIES, 'title', 'text'),
  'books.reading.summary': partsOf(['NOT_READ', 'READING'], 'title', 'text'),
  'books.authorship': AUTHORSHIPS.filter((authorship) => authorship !== 'NAMED'),
  'books.hero.greeting': ['day', 'evening'],
  'books.hero.stat': partsOf(['ALL', ...READING_PAGES], ...PLURALS),
  'books.statistics.pace': partsOf(['SLOW', 'AVERAGE', 'FAST'], 'name', 'text'),
  'books.statistics.timeline': ['books', 'pages', 'hours'],
  'books.lookup.field': LOOKUP_FIELDS,
  'books.lookup.source': SOURCES,
  'books.lookup.status': SOURCE_STATUSES,
  'books.backup.working': BACKUP_WORKS,
  'books.backup.parts': BACKUP_PARTS,
  'books.walk': [...WALKS, 'loadedDone', 'missingDataDone', 'done'],
  'books.copy.option': COPY_STATUSES,
  'books.copy.status': COPY_STATUSES,
  'books.reading.option': READING_STATUSES,
  'books.filter.readingShelf': READING_SHELVES,
  'books.series.slot': SERIES_SLOTS,
  'books.series.place': SERIES_SLOTS,
  'books.authorship.option': AUTHORSHIPS,
  'books.backup.formats': BOOK_BACKUP_FORMATS,
  'books.complete.data': MISSING_DATA,
};

function textOf(messages: unknown, key: string): unknown {
  return key
    .split('.')
    .reduce<unknown>(
      (node, part) => (node as Record<string, unknown> | undefined)?.[part],
      messages,
    );
}

describe('message keys built from values', () => {
  for (const [language, messages] of Object.entries(LANGUAGES)) {
    it(`have a text for every value in ${language}`, () => {
      const missing = Object.entries(NAMES_BUILT_FROM_VALUES)
        .flatMap(([prefix, values]) => values.map((value) => `${prefix}.${value}`))
        .filter((key) => typeof textOf(messages, key) !== 'string');

      expect(missing).toEqual([]);
    });
  }
});
