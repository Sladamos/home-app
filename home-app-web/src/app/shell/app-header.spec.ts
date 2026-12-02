import { ComponentFixture, TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { MemoryStorage } from '../../testing/memory-storage';
import { translationTesting } from '../../testing/translation-testing';
import { APP_STORAGE, BROWSER_LANGUAGES, PREFERS_LIGHT_THEME } from '../core/browser-tokens';
import { LanguageService } from '../core/i18n/language.service';
import { ThemeService } from '../core/theme/theme.service';
import { AppHeader } from './app-header';

describe('AppHeader', () => {
  let fixture: ComponentFixture<AppHeader>;

  async function renderHeader(): Promise<HTMLElement> {
    TestBed.configureTestingModule({
      imports: [AppHeader, translationTesting],
      providers: [
        provideRouter([]),
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: BROWSER_LANGUAGES, useValue: ['pl-PL'] },
        { provide: PREFERS_LIGHT_THEME, useValue: false },
      ],
    });
    TestBed.inject(ThemeService).start();
    TestBed.inject(LanguageService).start().subscribe();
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

  it('shows the library name in Polish with Polish marked as chosen', async () => {
    const header = await renderHeader();

    expect(header.querySelector('.brand')?.textContent).toContain('Biblioteka');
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
});
