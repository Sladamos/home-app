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

  function buttonLabelled(header: HTMLElement, text: string): HTMLButtonElement {
    const buttons = [...header.querySelectorAll('button')];
    const found = buttons.find((candidate) => candidate.textContent?.trim() === text);
    if (!found) {
      throw new Error(`No button "${text}"`);
    }
    return found;
  }

  function themeToggle(header: HTMLElement): HTMLButtonElement {
    const toggle = header.querySelector<HTMLButtonElement>('[data-testid="theme-toggle"]');
    if (!toggle) {
      throw new Error('No theme toggle');
    }
    return toggle;
  }

  it('shows the module name and HomeApp in Polish with Polish marked as chosen', async () => {
    const header = await renderHeader();

    expect(header.querySelector('.brand')?.textContent).toContain('Biblioteka');
    expect(header.querySelector('.brand small')?.textContent).toContain('HomeApp');
    expect(header.querySelector('[data-testid="module-menu"]')).toBeNull();
    expect(buttonLabelled(header, 'PL').getAttribute('aria-pressed')).toBe('true');
    expect(buttonLabelled(header, 'EN').getAttribute('aria-pressed')).toBe('false');
  });

  it('switches the whole header to English', async () => {
    const header = await renderHeader();

    buttonLabelled(header, 'EN').click();
    await fixture.whenStable();

    expect(header.querySelector('.brand')?.textContent).toContain('Library');
    expect(buttonLabelled(header, 'EN').getAttribute('aria-pressed')).toBe('true');
    expect(themeToggle(header).getAttribute('aria-label')).toBe('Switch to light mode');
  });

  it('switches to light mode and offers dark mode back', async () => {
    const header = await renderHeader();

    themeToggle(header).click();
    await fixture.whenStable();

    expect(document.documentElement.dataset['theme']).toBe('light');
    expect(themeToggle(header).getAttribute('aria-label')).toBe('Włącz tryb ciemny');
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
