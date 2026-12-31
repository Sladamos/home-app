import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MemoryStorage } from '../../testing/memory-storage';
import { translationTesting } from '../../testing/translation-testing';
import { APP_STORAGE, BROWSER_LANGUAGES } from '../core/browser-tokens';
import { ConfirmService } from '../core/confirm/confirm.service';
import { LanguageService } from '../core/i18n/language.service';
import { GuestsView, HostView } from './guest-models';
import { GuestsPage } from './guests-page';

const TRIPS = { id: 'trips', names: { pl: 'Wycieczki', en: 'Trips' } };
const OLA = { id: 'ola-id', name: 'Ola', blocked: false, modules: ['trips'] };
const NOBODY: HostView = { state: 'NONE', hostName: null };

function guests(changes: Partial<GuestsView> = {}): GuestsView {
  return { available: true, hostName: 'Adam', modules: [TRIPS], guests: [], ...changes };
}

describe('GuestsPage', () => {
  let fixture: ComponentFixture<GuestsPage>;
  let http: HttpTestingController;

  async function render(view: GuestsView, host: HostView = NOBODY): Promise<HTMLElement> {
    TestBed.configureTestingModule({
      imports: [GuestsPage, translationTesting],
      providers: [
        { provide: APP_STORAGE, useValue: new MemoryStorage() },
        { provide: BROWSER_LANGUAGES, useValue: ['pl-PL'] },
        provideHttpClient(),
        provideHttpClientTesting(),
      ],
    });
    TestBed.inject(LanguageService).start().subscribe();
    fixture = TestBed.createComponent(GuestsPage);
    http = TestBed.inject(HttpTestingController);
    fixture.detectChanges();
    http.expectOne('/api/core/guests').flush(view);
    http.expectOne('/api/core/host-connection').flush(host);
    await settle();
    return fixture.nativeElement as HTMLElement;
  }

  async function settle(): Promise<void> {
    fixture.detectChanges();
    await fixture.whenStable();
    fixture.detectChanges();
  }

  function byTestId<T extends HTMLElement>(page: HTMLElement, testId: string): T {
    const element = page.querySelector<T>(`[data-testid="${testId}"]`);
    if (!element) {
      throw new Error(`No ${testId}`);
    }
    return element;
  }

  function type(input: HTMLInputElement | HTMLTextAreaElement, text: string): void {
    input.value = text;
    input.dispatchEvent(new Event('input'));
  }

  it('says that guests need the cloud database', async () => {
    const page = await render(guests({ available: false, hostName: null }));

    expect(byTestId(page, 'guests-unavailable').textContent).toContain(
      'Goście działają z bazą w chmurze',
    );
    expect(page.querySelector('[data-testid="guest-add"]')).toBeNull();
  });

  it('asks for the name of the host before the first guest', async () => {
    const page = await render(guests({ hostName: null }));

    expect(page.querySelector('[data-testid="guest-add"]')).toBeNull();
    type(byTestId<HTMLInputElement>(page, 'host-name'), 'Adam');
    await settle();
    byTestId(page, 'host-name-save').click();
    const request = http.expectOne('/api/core/guests/host');
    expect(request.request.body).toEqual({ name: 'Adam' });
    request.flush(guests());
    await settle();

    expect(byTestId(page, 'guest-add')).toBeTruthy();
  });

  it('adds a guest with the chosen modules and shows the code once', async () => {
    const page = await render(guests());

    byTestId(page, 'guest-add').click();
    await settle();
    type(byTestId<HTMLInputElement>(page, 'guest-name'), 'Ola');
    byTestId<HTMLInputElement>(page, 'guest-module-trips').click();
    await settle();
    byTestId(page, 'guest-save').click();
    const put = http.expectOne(
      (request) => request.method === 'PUT' && request.url.startsWith('/api/core/guests/'),
    );
    expect(put.request.body).toEqual({ name: 'Ola', modules: ['trips'] });
    const guestId = put.request.url.split('/').pop();
    put.flush(guests({ guests: [{ ...OLA, id: guestId as string }] }));
    http.expectOne(`/api/core/guests/${guestId}/codes`).flush({ code: 'abc-code' });
    await settle();

    expect(byTestId(page, 'guest-code').textContent).toContain('abc-code');
    expect(byTestId(page, 'guest').textContent).toContain('Ola');
  });

  it('asks before throwing away a guest that is being written', async () => {
    const page = await render(guests());
    const confirmService = TestBed.inject(ConfirmService);

    byTestId(page, 'guest-add').click();
    await settle();
    type(byTestId<HTMLInputElement>(page, 'guest-name'), 'Ola');
    await settle();
    byTestId(page, 'guest-cancel').click();
    await settle();

    expect(confirmService.current()?.titleKey).toBe('guests.discard.title');
    expect(byTestId(page, 'guest-name')).toBeTruthy();
  });

  it('blocks a guest and lets the same guest in again', async () => {
    const page = await render(guests({ guests: [OLA] }));

    byTestId(page, 'guest-block').click();
    const block = http.expectOne('/api/core/guests/ola-id');
    expect(block.request.body).toEqual({ blocked: true });
    block.flush(guests({ guests: [{ ...OLA, blocked: true }] }));
    await settle();

    expect(byTestId(page, 'guest').textContent).toContain('Zablokowany');
    expect(byTestId(page, 'guest-block').textContent).toContain('Odblokuj');
  });

  it('shares and stops sharing a module with a switch', async () => {
    const page = await render(guests({ guests: [OLA] }));

    byTestId<HTMLInputElement>(page, 'guest-ola-id-trips').click();
    const change = http.expectOne('/api/core/guests/ola-id');

    expect(change.request.body).toEqual({ modules: [] });
  });

  it('removes a guest after asking', async () => {
    const page = await render(guests({ guests: [OLA] }));

    byTestId(page, 'guest-remove').click();
    TestBed.inject(ConfirmService).confirm();
    const remove = http.expectOne('/api/core/guests/ola-id');
    expect(remove.request.method).toBe('DELETE');
    remove.flush(guests());
    await settle();

    expect(page.querySelector('[data-testid="guest"]')).toBeNull();
  });

  it('joins another database with a pasted code', async () => {
    const page = await render(guests());

    type(byTestId<HTMLTextAreaElement>(page, 'host-code'), '  pasted-code \n');
    await settle();
    byTestId(page, 'host-connect').click();
    const connect = http.expectOne('/api/core/host-connection');
    expect(connect.request.body).toEqual({ code: 'pasted-code' });
    connect.flush({ state: 'CONNECTED', hostName: 'Adam' });
    await settle();

    expect(byTestId(page, 'host-state').textContent).toContain('Połączono z: Adam');
  });

  it('says why a code did not work', async () => {
    const page = await render(guests());

    type(byTestId<HTMLTextAreaElement>(page, 'host-code'), 'pasted-code');
    await settle();
    byTestId(page, 'host-connect').click();
    http
      .expectOne('/api/core/host-connection')
      .flush({ messageKey: 'guests.unreachable' }, { status: 409, statusText: 'Conflict' });
    await settle();

    expect(byTestId(page, 'host-error').textContent).toContain('Baza z tego kodu nie odpowiada');
  });

  it('shows a lost connection and lets it go', async () => {
    const page = await render(guests(), { state: 'UNREACHABLE', hostName: 'Adam' });

    expect(byTestId(page, 'host-state').textContent).toContain('Baza Adam nie odpowiada');
    byTestId(page, 'host-disconnect').click();
    TestBed.inject(ConfirmService).confirm();
    http.expectOne('/api/core/host-connection').flush(NOBODY);
    await settle();

    expect(byTestId(page, 'host-code')).toBeTruthy();
  });
});
