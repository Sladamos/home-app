import { DOCUMENT, Injectable, computed, inject, signal } from '@angular/core';
import { Title } from '@angular/platform-browser';
import { Translation, TranslocoService } from '@jsverse/transloco';
import { EMPTY, Observable } from 'rxjs';
import { catchError, finalize, tap } from 'rxjs/operators';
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

  private readonly loadingLanguage = signal<AppLanguage | null>(null);

  readonly current = this.currentLanguage.asReadonly();
  readonly switching = computed(() => this.loadingLanguage() !== null);

  start(): Observable<Translation> {
    this.translocoService
      .selectTranslate('app.documentTitle')
      .subscribe((documentTitle: string) => this.title.setTitle(documentTitle));
    const initialLanguage = this.initialLanguage();
    return this.switchTo(initialLanguage);
  }

  use(language: AppLanguage): void {
    this.switchTo(language).subscribe();
  }

  private switchTo(language: AppLanguage): Observable<Translation> {
    this.loadingLanguage.set(language);
    const loading = this.translocoService.load(language);
    return loading.pipe(
      tap(() => this.applyIfStillWanted(language)),
      catchError(() => EMPTY),
      finalize(() => this.finishLoading(language)),
    );
  }

  private applyIfStillWanted(language: AppLanguage): void {
    if (this.loadingLanguage() === language) {
      this.apply(language);
    }
  }

  private finishLoading(language: AppLanguage): void {
    if (this.loadingLanguage() === language) {
      this.loadingLanguage.set(null);
    }
  }

  private apply(language: AppLanguage): void {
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
