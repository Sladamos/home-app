import { InjectionToken } from '@angular/core';

export const APP_STORAGE = new InjectionToken<Storage>('APP_STORAGE', {
  providedIn: 'root',
  factory: () => localStorage,
});

export const BROWSER_LANGUAGES = new InjectionToken<readonly string[]>('BROWSER_LANGUAGES', {
  providedIn: 'root',
  factory: () => navigator.languages,
});

export const PREFERS_LIGHT_THEME = new InjectionToken<boolean>('PREFERS_LIGHT_THEME', {
  providedIn: 'root',
  factory: () => window.matchMedia?.('(prefers-color-scheme: light)').matches ?? false,
});
