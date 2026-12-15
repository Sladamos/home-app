import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MemoryStorage } from '../../testing/memory-storage';
import { translationTesting } from '../../testing/translation-testing';
import { APP_STORAGE, BROWSER_LANGUAGES } from '../core/browser-tokens';
import { ClockService } from '../core/clock.service';
import { LanguageService } from '../core/i18n/language.service';
import { PhonesPage } from './phones-page';

const NOW = new Date('2026-12-15T10:00:00Z');

function phone(name: string, disconnectsAt: string) {
  return { id: name, name, lastSeenAt: '2026-12-14T08:14:00Z', disconnectsAt };
}

describe('PhonesPage', () => {
  async function renderPhones(): Promise<HTMLElement> {
    TestBed.configureTestingModule({
      imports: [PhonesPage, translationTesting],
      providers: [
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: BROWSER_LANGUAGES, useValue: ['pl-PL'] },
        { provide: ClockService, useValue: { now: () => NOW } },
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    TestBed.inject(LanguageService).start().subscribe();
    const fixture = TestBed.createComponent(PhonesPage);
    fixture.detectChanges();
    TestBed.inject(HttpTestingController)
      .expectOne('/api/core/phones')
      .flush({
        available: true,
        phoneAppUrl: 'https://a.pl',
        phones: [
          phone('Pixel 8', '2027-01-10T10:00:00Z'),
          phone('Samsung A52', '2026-12-20T10:00:00Z'),
        ],
      });
    await fixture.whenStable();
    return fixture.nativeElement as HTMLElement;
  }

  it('tells every phone until when it stays connected and warns in its last week', async () => {
    const page = await renderPhones();
    const [later, soon] = [...page.querySelectorAll<HTMLElement>('[data-testid="phone-ends"]')];

    expect(later.textContent).toContain('Aktywny do: 10 stycznia 2027');
    expect(later.classList).not.toContain('soon');
    expect(soon.textContent).toContain('Połącz go ponownie do: 20 grudnia 2026');
    expect(soon.classList).toContain('soon');
  });
});
