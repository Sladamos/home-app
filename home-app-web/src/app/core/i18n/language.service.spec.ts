import { TestBed } from '@angular/core/testing';
import { Title } from '@angular/platform-browser';
import { TranslocoService } from '@jsverse/transloco';
import { MemoryStorage } from '../../../testing/memory-storage';
import { translationTesting } from '../../../testing/translation-testing';
import { APP_STORAGE, BROWSER_LANGUAGES } from '../browser-tokens';
import { LanguageService } from './language.service';

describe('LanguageService', () => {
  let storage: MemoryStorage;

  function startWith(browserLanguages: readonly string[]): LanguageService {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        { provide: APP_STORAGE, useValue: storage },
        { provide: BROWSER_LANGUAGES, useValue: browserLanguages },
      ],
    });
    const languageService = TestBed.inject(LanguageService);
    languageService.start();
    return languageService;
  }

  beforeEach(() => {
    storage = new MemoryStorage();
  });

  it('starts in Polish when the browser prefers Polish', () => {
    const languageService = startWith(['pl-PL', 'en-US']);

    expect(languageService.current()).toBe('pl');
    expect(document.documentElement.lang).toBe('pl');
  });

  it('starts in English when the browser prefers English', () => {
    const languageService = startWith(['en-GB', 'pl']);

    expect(languageService.current()).toBe('en');
    expect(TestBed.inject(TranslocoService).getActiveLang()).toBe('en');
  });

  it('falls back to Polish for a language it does not know', () => {
    const languageService = startWith(['de-DE', 'fr']);

    expect(languageService.current()).toBe('pl');
  });

  it('prefers the language chosen earlier over the browser', () => {
    storage.setItem('home-app.language', 'en');

    const languageService = startWith(['pl-PL']);

    expect(languageService.current()).toBe('en');
  });

  it('remembers a switch and translates the page title', () => {
    const languageService = startWith(['pl-PL']);

    languageService.use('en');

    expect(storage.getItem('home-app.language')).toBe('en');
    expect(document.documentElement.lang).toBe('en');
    expect(TestBed.inject(Title).getTitle()).toBe('Library');
  });
});
