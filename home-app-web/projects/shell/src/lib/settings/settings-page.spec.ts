import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MemoryStorage } from '../../testing/memory-storage';
import { translationTesting } from '../../testing/translation-testing';
import { APP_STORAGE, BROWSER_LANGUAGES, PREFERS_LIGHT_THEME } from '../core/browser-tokens';
import { LanguageService } from '../core/i18n/language.service';
import { ThemeService } from '../core/theme/theme.service';
import { ToastService } from '../core/toast/toast.service';
import { CURRENT_MODULE } from '../modules/home-app-module';
import { SettingsPage } from './settings-page';

const SHORTCUT = '/api/core/desktop-shortcut';
const PHONES = '/api/core/phones';
const CHOICE = '/api/core/module-choice';
const NO_CHOICE = { available: false, downloadableKnown: false, restartNeeded: false, modules: [] };
const NO_PHONES = { available: false, phoneAppUrl: '', phones: [] };

describe('SettingsPage', () => {
  let fixture: ComponentFixture<SettingsPage>;
  let http: HttpTestingController;

  async function renderSettings(shortcut: {
    available: boolean;
    onDesktop: boolean;
  }): Promise<HTMLElement> {
    TestBed.configureTestingModule({
      imports: [SettingsPage, translationTesting],
      providers: [
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: BROWSER_LANGUAGES, useValue: ['pl-PL'] },
        { provide: PREFERS_LIGHT_THEME, useValue: false },
        {
          provide: CURRENT_MODULE,
          useValue: { id: 'books', names: { pl: 'Biblioteka', en: 'Library' } },
        },
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    TestBed.inject(ThemeService).start();
    TestBed.inject(LanguageService).start().subscribe();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(SettingsPage);
    fixture.detectChanges();
    http.expectOne(SHORTCUT).flush(shortcut);
    http.expectOne(CHOICE).flush(NO_CHOICE);
    http.expectOne(PHONES).flush(NO_PHONES);
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  function control(page: HTMLElement, testId: string): HTMLElement {
    const found = page.querySelector<HTMLElement>(`[data-testid="${testId}"]`);
    if (!found) {
      throw new Error(`No ${testId}`);
    }
    return found;
  }

  it('switches the language and marks the chosen one', async () => {
    const page = await renderSettings({ available: false, onDesktop: false });
    expect(control(page, 'language-pl').getAttribute('aria-pressed')).toBe('true');

    control(page, 'language-en').click();
    await fixture.whenStable();

    expect(control(page, 'language-en').getAttribute('aria-pressed')).toBe('true');
    expect(control(page, 'language-pl').getAttribute('aria-pressed')).toBe('false');
    expect(page.querySelector('h2')?.textContent).toContain('Settings');
  });

  it('switches between light and dark mode', async () => {
    const page = await renderSettings({ available: false, onDesktop: false });
    expect(control(page, 'theme-dark').getAttribute('aria-pressed')).toBe('true');

    control(page, 'theme-light').click();
    await fixture.whenStable();

    expect(document.documentElement.dataset['theme']).toBe('light');
    expect(control(page, 'theme-light').getAttribute('aria-pressed')).toBe('true');

    control(page, 'theme-light').click();
    await fixture.whenStable();

    expect(document.documentElement.dataset['theme']).toBe('light');
  });

  it('offers no desktop shortcut when HomeApp was not installed', async () => {
    const page = await renderSettings({ available: false, onDesktop: false });

    expect(page.querySelector('[data-testid="desktop-shortcut"]')).toBeNull();
    expect(page.querySelector('[data-testid="phones-unavailable"]')).not.toBeNull();
  });

  it('puts the shortcut on the desktop and takes it away again', async () => {
    const page = await renderSettings({ available: true, onDesktop: false });
    const shortcutSwitch = control(page, 'desktop-shortcut') as HTMLInputElement;
    expect(shortcutSwitch.checked).toBe(false);

    shortcutSwitch.click();
    const putting = http.expectOne({ method: 'PUT', url: SHORTCUT });
    putting.flush({ available: true, onDesktop: true });
    await fixture.whenStable();
    expect(shortcutSwitch.checked).toBe(true);

    shortcutSwitch.click();
    http
      .expectOne({ method: 'DELETE', url: SHORTCUT })
      .flush(null, { status: 204, statusText: 'No Content' });
    await fixture.whenStable();
    expect(shortcutSwitch.checked).toBe(false);
  });

  it('shows the real state again when the shortcut could not be changed', async () => {
    const page = await renderSettings({ available: true, onDesktop: false });
    const shortcutSwitch = control(page, 'desktop-shortcut') as HTMLInputElement;

    shortcutSwitch.click();
    await fixture.whenStable();
    expect(shortcutSwitch.disabled).toBe(true);
    http
      .expectOne({ method: 'PUT', url: SHORTCUT })
      .flush(null, { status: 500, statusText: 'Error' });
    await fixture.whenStable();

    expect(shortcutSwitch.checked).toBe(false);
    expect(TestBed.inject(ToastService).current()?.messageKey).toBe('settings.shortcut.failed');
  });
});
