import { DOCUMENT, Injectable, inject, signal } from '@angular/core';
import { APP_STORAGE, PREFERS_LIGHT_THEME } from '../browser-tokens';
import { AppTheme } from './app-theme';

const STORAGE_KEY = 'home-app.theme';

@Injectable({ providedIn: 'root' })
export class ThemeService {
  private readonly document = inject(DOCUMENT);
  private readonly storage = inject(APP_STORAGE);
  private readonly prefersLightTheme = inject(PREFERS_LIGHT_THEME);
  private readonly currentTheme = signal<AppTheme>('dark');

  readonly current = this.currentTheme.asReadonly();

  start(): void {
    const initialTheme = this.initialTheme();
    this.use(initialTheme);
  }

  toggle(): void {
    const next: AppTheme = this.currentTheme() === 'dark' ? 'light' : 'dark';
    this.use(next);
  }

  private use(theme: AppTheme): void {
    this.currentTheme.set(theme);
    this.document.documentElement.dataset['theme'] = theme;
    this.storage.setItem(STORAGE_KEY, theme);
  }

  private initialTheme(): AppTheme {
    const stored = this.storage.getItem(STORAGE_KEY);
    if (stored === 'dark' || stored === 'light') {
      return stored;
    }
    return this.prefersLightTheme ? 'light' : 'dark';
  }
}
