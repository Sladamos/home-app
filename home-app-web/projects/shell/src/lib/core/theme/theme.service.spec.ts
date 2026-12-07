import { TestBed } from '@angular/core/testing';
import { MemoryStorage } from '../../../testing/memory-storage';
import { APP_STORAGE, PREFERS_LIGHT_THEME } from '../browser-tokens';
import { ThemeService } from './theme.service';

describe('ThemeService', () => {
  let storage: MemoryStorage;

  function startWith(prefersLightTheme: boolean): ThemeService {
    TestBed.configureTestingModule({
      providers: [
        { provide: APP_STORAGE, useValue: storage },
        { provide: PREFERS_LIGHT_THEME, useValue: prefersLightTheme },
      ],
    });
    const themeService = TestBed.inject(ThemeService);
    themeService.start();
    return themeService;
  }

  beforeEach(() => {
    storage = new MemoryStorage();
  });

  it('starts dark unless the system prefers light', () => {
    expect(startWith(false).current()).toBe('dark');
    expect(document.documentElement.dataset['theme']).toBe('dark');
  });

  it('follows a system that prefers light', () => {
    expect(startWith(true).current()).toBe('light');
  });

  it('prefers the theme chosen earlier over the system', () => {
    storage.setItem('home-app.theme', 'light');

    expect(startWith(false).current()).toBe('light');
  });

  it('toggles between dark and light and remembers the choice', () => {
    const themeService = startWith(false);

    themeService.toggle();

    expect(themeService.current()).toBe('light');
    expect(document.documentElement.dataset['theme']).toBe('light');
    expect(storage.getItem('home-app.theme')).toBe('light');

    themeService.toggle();

    expect(themeService.current()).toBe('dark');
  });
});
