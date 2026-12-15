import { ComponentFixture, DeferBlockState, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MemoryStorage } from '../../testing/memory-storage';
import { translationTesting } from '../../testing/translation-testing';
import { APP_STORAGE, BROWSER_LANGUAGES, PREFERS_LIGHT_THEME } from '../core/browser-tokens';
import { LanguageService } from '../core/i18n/language.service';
import { ThemeService } from '../core/theme/theme.service';
import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { CURRENT_MODULE, HomeAppModule } from '../modules/home-app-module';
import { InstalledModulesService } from '../modules/installed-modules.service';
import { AppHeader } from './app-header';

const LIBRARY: HomeAppModule = {
  id: 'books',
  path: '/books',
  icon: 'book',
  accent: 'violet',
  names: { pl: 'Biblioteka', en: 'Library' },
};

const FINANCE: HomeAppModule = {
  id: 'finance',
  path: '/finance',
  icon: 'dollar',
  accent: 'teal',
  names: { pl: 'Finanse', en: 'Finance' },
};

describe('AppHeader', () => {
  let fixture: ComponentFixture<AppHeader>;

  async function renderHeader(modules: readonly HomeAppModule[] = [LIBRARY]): Promise<HTMLElement> {
    TestBed.configureTestingModule({
      imports: [AppHeader, translationTesting],
      providers: [
        provideRouter([]),
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: BROWSER_LANGUAGES, useValue: ['pl-PL'] },
        { provide: PREFERS_LIGHT_THEME, useValue: false },
        { provide: CURRENT_MODULE, useValue: LIBRARY },
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    TestBed.inject(ThemeService).start();
    TestBed.inject(LanguageService).start().subscribe();
    TestBed.inject(InstalledModulesService).load();
    TestBed.inject(HttpTestingController).expectOne('/api/core/modules').flush(modules);
    fixture = TestBed.createComponent(AppHeader);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('shows the module name and HomeApp with a way to the settings', async () => {
    const header = await renderHeader();
    const settings = header.querySelector('[data-testid="settings-open"]');

    expect(header.querySelector('.brand')?.textContent).toContain('Biblioteka');
    expect(header.querySelector('.brand small')?.textContent).toContain('HomeApp');
    expect(header.querySelector('[data-testid="module-menu"]')).toBeNull();
    expect(settings?.getAttribute('href')).toBe('/settings');
    expect(settings?.getAttribute('aria-label')).toBe('Ustawienia');
  });

  it('names the module in the chosen language', async () => {
    const header = await renderHeader();

    TestBed.inject(LanguageService).use('en');
    await fixture.whenStable();

    expect(header.querySelector('.brand')?.textContent).toContain('Library');
    expect(header.querySelector('[data-testid="settings-open"]')?.getAttribute('aria-label')).toBe(
      'Settings',
    );
  });

  it('lets the user go to another installed module from the module name', async () => {
    const header = await renderHeader([LIBRARY, FINANCE]);
    const [moduleMenu] = await fixture.getDeferBlocks();
    await moduleMenu.render(DeferBlockState.Complete);

    const menuButton = header.querySelector<HTMLButtonElement>('[data-testid="module-menu"]');
    menuButton?.click();
    await fixture.whenStable();
    const options = [
      ...document.querySelectorAll<HTMLAnchorElement>('[data-testid="module-option"]'),
    ];

    expect(menuButton?.textContent).toContain('Biblioteka');
    expect(options.map((option) => option.textContent?.trim())).toEqual(['Biblioteka', 'Finanse']);
    expect(options[0].getAttribute('aria-current')).toBe('page');
    expect(options[1].getAttribute('href')).toBe('/finance');
  });

  it('marks every module in the menu and the current one with its own accent', async () => {
    const header = await renderHeader([LIBRARY, FINANCE]);
    const [moduleMenu] = await fixture.getDeferBlocks();
    await moduleMenu.render(DeferBlockState.Complete);

    header.querySelector<HTMLButtonElement>('[data-testid="module-menu"]')?.click();
    await fixture.whenStable();
    const accents = [
      ...document.querySelectorAll<HTMLElement>('[data-testid="module-option"] .logo'),
    ].map((logo) => logo.dataset['accent']);
    const currentLogo = header.querySelector<HTMLElement>('[data-testid="module-menu"] .logo');

    expect(accents).toEqual(['violet', 'teal']);
    expect(currentLogo?.dataset['accent']).toBe('violet');
  });
});
