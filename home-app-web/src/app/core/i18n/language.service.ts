import { DOCUMENT, Injectable, inject, signal } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { TranslocoService } from '@jsverse/transloco';
import { APP_STORAGE, BROWSER_LANGUAGES } from '../browser-tokens';
import { APP_LANGUAGES, AppLanguage, DEFAULT_LANGUAGE } from './app-language';

const STORAGE_KEY = 'home-app.language';

@Injectable({ providedIn: 'root' })
export class LanguageService {
  private readonly translocoService = inject(TranslocoService);
  private readonly document = inject(DOCUMENT);
  private readonly title = inject(Title);
  private readonly storage = inject(APP_STORAGE);
  private readonly browserLanguages = inject(BROWSER_LANGUAGES);
  private readonly currentLanguage = signal<AppLanguage>(DEFAULT_LANGUAGE);

  readonly current = this.currentLanguage.asReadonly();

  start(): void {
    this.translocoService
      .selectTranslate('app.documentTitle')
      .subscribe((documentTitle: string) => this.title.setTitle(documentTitle));
    const initialLanguage = this.initialLanguage();
    this.use(initialLanguage);
  }

  use(language: AppLanguage): void {
    this.translocoService.setActiveLang(language);
    this.currentLanguage.set(language);
    this.document.documentElement.lang = language;
    this.storage.setItem(STORAGE_KEY, language);
  }

  private initialLanguage(): AppLanguage {
    const stored = this.storage.getItem(STORAGE_KEY);
    const candidates = [stored ?? '', ...this.browserLanguages];
    const supported = candidates
      .map((candidate) => candidate.slice(0, 2).toLowerCase())
      .find((code): code is AppLanguage => APP_LANGUAGES.includes(code as AppLanguage));
    return supported ?? DEFAULT_LANGUAGE;
  }
}
