import { TestBed } from '@angular/core/testing';
import { MemoryStorage } from '../../../testing/memory-storage';
import { translationTesting } from '../../../testing/translation-testing';
import { APP_STORAGE, BROWSER_LANGUAGES } from '../browser-tokens';
import { LanguageService } from './language.service';
import { LocalFormatService } from './local-format.service';

describe('LocalFormatService', () => {
  let languageService: LanguageService;
  let localFormatService: LocalFormatService;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: BROWSER_LANGUAGES, useValue: ['pl-PL'] },
      ],
    });
    languageService = TestBed.inject(LanguageService);
    languageService.start().subscribe();
    localFormatService = TestBed.inject(LocalFormatService);
  });

  it('formats dates in the chosen language', () => {
    expect(localFormatService.longDate('2026-10-10')).toBe('10 października 2026');

    languageService.use('en');

    expect(localFormatService.longDate('2026-10-10')).toBe('10 October 2026');
  });

  it('formats a moment in the chosen language', () => {
    expect(localFormatService.dateAndTime('2026-10-10T08:05:00')).toBe(
      '10 października 2026, 08:05',
    );

    languageService.use('en');

    expect(localFormatService.dateAndTime('2026-10-10T18:05:00')).toBe('10 October 2026, 18:05');
  });

  it('names the weekday of a date', () => {
    expect(localFormatService.weekdayAndDay('2026-12-24', 'long')).toBe('czwartek, 24 grudnia');
    expect(localFormatService.weekdayAndDay('2026-12-24', 'short')).toBe('czw., 24 grudnia');
    expect(localFormatService.weekday('2026-12-24')).toBe('czwartek');
    expect(localFormatService.dayAndLongMonth('2026-12-24')).toBe('24 grudnia');

    languageService.use('en');

    expect(localFormatService.weekday('2026-12-24')).toBe('Thursday');
    expect(localFormatService.dayAndLongMonth('2026-12-24')).toBe('24 December');
  });

  it('starts the week on Monday', () => {
    languageService.use('en');

    expect(localFormatService.weekdayNames()).toEqual([
      'Mon',
      'Tue',
      'Wed',
      'Thu',
      'Fri',
      'Sat',
      'Sun',
    ]);
  });

  it('picks the Polish plural form', () => {
    expect(localFormatService.pluralKey('books.hero.stat.ALL', 1)).toBe('books.hero.stat.ALL.one');
    expect(localFormatService.pluralKey('books.hero.stat.ALL', 3)).toBe('books.hero.stat.ALL.few');
    expect(localFormatService.pluralKey('books.hero.stat.ALL', 15)).toBe(
      'books.hero.stat.ALL.many',
    );
  });

  it('picks the English plural form', () => {
    languageService.use('en');

    expect(localFormatService.pluralKey('books.toast.purged', 1)).toBe('books.toast.purged.one');
    expect(localFormatService.pluralKey('books.toast.purged', 3)).toBe('books.toast.purged.other');
  });
});
