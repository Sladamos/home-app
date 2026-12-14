import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { ComponentFixture, TestBed } from '@angular/core/testing';
import { translationTesting } from '../../testing/translation-testing';
import { PAIRING_REFRESH_MILLIS, PhonePairing } from './phone-pairing';

const FIRST = '3f1c2a9e-8d4b-4c7a-9f0e-1b2c3d4e5f60';
const SECOND = '0b6c1d2e-3f40-4a5b-8c6d-7e8f90a1b2c3';
const PAIRINGS = '/api/core/phone-pairings';
const CODE = { code: 'data:image/png;base64,AA', expiresAt: '2026-12-14T13:00:00Z' };
const PIXEL = { name: 'Pixel 8', number: '4821' };

describe('PhonePairing', () => {
  let http: HttpTestingController;
  let fixture: ComponentFixture<PhonePairing>;
  let connections: number;

  function element(testId: string): HTMLElement | null {
    fixture.detectChanges();
    const host = fixture.nativeElement as HTMLElement;
    return host.querySelector<HTMLElement>(`[data-testid="${testId}"]`);
  }

  function refresh(waitingPhone: typeof PIXEL | null, expired = false): void {
    vi.advanceTimersByTime(PAIRING_REFRESH_MILLIS);
    http.expectOne(`${PAIRINGS}/${FIRST}`).flush({ ...CODE, expired, waitingPhone });
  }

  beforeEach(() => {
    vi.useFakeTimers();
    vi.spyOn(crypto, 'randomUUID').mockReturnValueOnce(FIRST).mockReturnValueOnce(SECOND);
    TestBed.configureTestingModule({
      imports: [PhonePairing, translationTesting],
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    http = TestBed.inject(HttpTestingController);
    fixture = TestBed.createComponent(PhonePairing);
    connections = 0;
    fixture.componentInstance.connected.subscribe(() => connections++);
    fixture.detectChanges();
    http.expectOne({ method: 'PUT', url: `${PAIRINGS}/${FIRST}` }).flush(CODE);
  });

  afterEach(() => {
    vi.useRealTimers();
    vi.restoreAllMocks();
  });

  it('shows the code until a phone scans it, then its name and number', () => {
    refresh(null);
    expect(element('phone-pairing-code')).not.toBeNull();
    expect(element('waiting-phone')).toBeNull();

    refresh(PIXEL);

    expect(element('phone-pairing-code')).toBeNull();
    expect(element('waiting-phone')?.textContent).toContain('Pixel 8');
    expect(element('waiting-phone')?.textContent).toContain('4821');
  });

  it('connects the phone after the confirmation and loads the phones again', () => {
    refresh(PIXEL);

    element('phone-confirm')?.click();
    expect(connections).toBe(0);
    http.expectOne({ method: 'PUT', url: `${PAIRINGS}/${FIRST}/confirmation` }).flush(null);

    expect(connections).toBe(1);
    http.expectOne('/api/core/phones');
    fixture.destroy();
    http.expectNone({ method: 'DELETE' });
  });

  it('rejects the phone by cancelling its code and shows a new one', () => {
    refresh(PIXEL);

    element('phone-reject')?.click();

    http.expectOne({ method: 'DELETE', url: `${PAIRINGS}/${FIRST}` });
    http.expectOne({ method: 'PUT', url: `${PAIRINGS}/${SECOND}` }).flush(CODE);
    expect(element('waiting-phone')).toBeNull();
    expect(element('phone-pairing-code')).not.toBeNull();
  });

  it('does not let an expired code connect a phone', () => {
    refresh(PIXEL, true);

    expect(element('waiting-phone')).toBeNull();
    expect(element('phone-pairing-code')).toBeNull();
    expect(element('phone-pairing-again')).not.toBeNull();
  });

  it('cancels the code when the window is closed', () => {
    fixture.destroy();

    http.expectOne({ method: 'DELETE', url: `${PAIRINGS}/${FIRST}` });
    vi.advanceTimersByTime(PAIRING_REFRESH_MILLIS);
    http.expectNone({ method: 'GET' });
  });

  it('cancels a code that arrives after the window was closed', () => {
    const late = TestBed.createComponent(PhonePairing);
    late.detectChanges();
    const start = http.expectOne({ method: 'PUT', url: `${PAIRINGS}/${SECOND}` });
    late.destroy();
    http.expectOne({ method: 'DELETE', url: `${PAIRINGS}/${SECOND}` });

    start.flush(CODE);

    http.expectOne({ method: 'DELETE', url: `${PAIRINGS}/${SECOND}` });
  });
});
