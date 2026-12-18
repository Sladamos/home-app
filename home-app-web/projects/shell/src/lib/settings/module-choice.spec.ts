import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MemoryStorage } from '../../testing/memory-storage';
import { translationTesting } from '../../testing/translation-testing';
import { APP_STORAGE, BROWSER_LANGUAGES, PREFERS_LIGHT_THEME } from '../core/browser-tokens';
import { LanguageService } from '../core/i18n/language.service';
import { ToastService } from '../core/toast/toast.service';
import { CURRENT_MODULE } from '../modules/home-app-module';
import { OfferedModule } from './module-choice.service';
import { SettingsPage } from './settings-page';

const CHOICE = '/api/core/module-choice';
const LIBRARY: OfferedModule = {
  id: 'books',
  names: { pl: 'Biblioteka', en: 'Library' },
  version: '2.6.0',
  requiredCore: '2.5.0',
  installed: true,
  downloadBytes: 0,
  chosen: true,
  available: true,
};
const ORGANIZER: OfferedModule = {
  ...LIBRARY,
  id: 'organizer',
  names: { pl: 'Organizer', en: 'Organizer' },
  version: '1.2.0',
  installed: false,
  downloadBytes: 3 * 1024 * 1024,
  chosen: false,
};

describe('modules in the settings', () => {
  let fixture: ComponentFixture<SettingsPage>;
  let http: HttpTestingController;
  let page: HTMLElement;

  beforeEach(() => {
    TestBed.configureTestingModule({
      imports: [SettingsPage, translationTesting],
      providers: [
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: BROWSER_LANGUAGES, useValue: ['pl-PL'] },
        { provide: PREFERS_LIGHT_THEME, useValue: false },
        { provide: CURRENT_MODULE, useValue: { id: 'books', names: LIBRARY.names } },
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    TestBed.inject(LanguageService).start().subscribe();
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(SettingsPage);
    fixture.detectChanges();
    page = fixture.nativeElement as HTMLElement;
  });

  function view(modules: readonly OfferedModule[], restartNeeded = false) {
    return { available: true, downloadableKnown: true, restartNeeded, modules };
  }

  async function show(modules: readonly OfferedModule[]): Promise<void> {
    http.expectOne(CHOICE).flush(view(modules));
    await fixture.whenStable();
  }

  function control<T extends HTMLElement>(testId: string): T | null {
    return page.querySelector<T>(`[data-testid="${testId}"]`);
  }

  function moduleSwitch(id: string): HTMLInputElement {
    const found = control<HTMLInputElement>(`module-${id}`);
    if (!found) {
      throw new Error(`No switch of ${id}`);
    }
    return found;
  }

  it('shows what is on and how much there is to download', async () => {
    await show([LIBRARY, ORGANIZER]);

    expect(moduleSwitch('books').checked).toBe(true);
    expect(moduleSwitch('organizer').checked).toBe(false);
    expect(control('settings-modules')?.textContent).toContain('Wersja 2.6.0');
    expect(control('settings-modules')?.textContent).toContain('3,0 MB do pobrania');
    expect(control('restart')).toBeNull();
  });

  it('downloads a module that is turned on and offers a restart', async () => {
    await show([LIBRARY, ORGANIZER]);

    moduleSwitch('organizer').click();
    await fixture.whenStable();
    expect(moduleSwitch('organizer').disabled).toBe(true);
    expect(control('settings-modules')?.textContent).toContain('Pobieram…');
    const installed = { ...ORGANIZER, installed: true, chosen: true };
    http
      .expectOne({ method: 'PUT', url: `${CHOICE}/modules/organizer` })
      .flush(view([LIBRARY, installed], true));
    await fixture.whenStable();

    expect(moduleSwitch('organizer').checked).toBe(true);
    control('restart')?.click();
    await fixture.whenStable();
    http.expectOne({ method: 'PUT', url: `${CHOICE}/restart` }).flush(null);
    expect(control('restarting')?.textContent).toContain('w nowej karcie');
  });

  it('shows the real state again when a module could not be changed', async () => {
    await show([LIBRARY, ORGANIZER]);

    moduleSwitch('organizer').click();
    http
      .expectOne({ method: 'PUT', url: `${CHOICE}/modules/organizer` })
      .flush(null, { status: 503, statusText: 'Service Unavailable' });
    await fixture.whenStable();

    expect(moduleSwitch('organizer').checked).toBe(false);
    expect(moduleSwitch('organizer').disabled).toBe(false);
    expect(TestBed.inject(ToastService).current()?.messageKey).toBe('settings.modules.failed');
  });

  it('never lets the only module be turned off', async () => {
    await show([LIBRARY, ORGANIZER]);
    expect(moduleSwitch('books').disabled).toBe(true);
  });

  it('turns a module off and keeps its data', async () => {
    await show([LIBRARY, { ...ORGANIZER, installed: true, chosen: true }]);

    moduleSwitch('organizer').click();
    http
      .expectOne({ method: 'DELETE', url: `${CHOICE}/modules/organizer` })
      .flush(view([LIBRARY, { ...ORGANIZER, installed: true }], true));
    await fixture.whenStable();

    expect(moduleSwitch('organizer').checked).toBe(false);
    expect(control('settings-modules')?.textContent).toContain('dane zostają w bazie');
  });

  it('does not offer a module that needs a newer HomeApp', async () => {
    await show([LIBRARY, { ...ORGANIZER, available: false, requiredCore: '3.0.0' }]);

    expect(moduleSwitch('organizer').disabled).toBe(true);
    expect(control('settings-modules')?.textContent).toContain('Wymaga HomeApp 3.0.0');
  });

  it('lets the list be loaded again after a failure', async () => {
    http.expectOne(CHOICE).flush(null, { status: 500, statusText: 'Error' });
    await fixture.whenStable();

    control('modules-retry')?.click();
    await show([LIBRARY, ORGANIZER]);

    expect(moduleSwitch('books').checked).toBe(true);
  });

  it('hides the modules when HomeApp was not installed', async () => {
    http.expectOne(CHOICE).flush({ ...view([]), available: false });
    await fixture.whenStable();

    expect(control('settings-modules')).toBeNull();
  });
});
