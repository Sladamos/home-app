import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ConfirmService } from '../core/confirm/confirm.service';
import { ToastService } from '../core/toast/toast.service';
import { PhonesService } from './phones.service';

const PHONES = '/api/core/phones';
const PIXEL = {
  id: 'phone-1',
  name: 'Pixel 8',
  lastSeenAt: '2026-12-14T08:14:00Z',
  disconnectsAt: '2027-03-14T08:14:00Z',
};

describe('PhonesService', () => {
  let phonesService: PhonesService;
  let confirmService: ConfirmService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting()],
    });
    phonesService = TestBed.inject(PhonesService);
    confirmService = TestBed.inject(ConfirmService);
    http = TestBed.inject(HttpTestingController);
    phonesService.load();
  });

  it('offers no phones when HomeApp does not know them yet', () => {
    http.expectOne(PHONES).flush(null, { status: 404, statusText: 'Not Found' });

    expect(phonesService.available()).toBe(false);
    expect(phonesService.phones()).toEqual([]);
  });

  it('disconnects a phone only after a confirmation', () => {
    http.expectOne(PHONES).flush({ available: true, phoneAppUrl: 'https://a.pl', phones: [PIXEL] });

    phonesService.disconnect(PIXEL);
    expect(confirmService.current()?.params).toEqual({ name: 'Pixel 8' });
    http.expectNone(`${PHONES}/phone-1`);

    confirmService.confirm();
    http.expectOne({ method: 'DELETE', url: `${PHONES}/phone-1` }).flush(null);
    http.expectOne(PHONES).flush({ available: true, phoneAppUrl: 'https://a.pl', phones: [] });
    expect(phonesService.phones()).toEqual([]);
  });

  it('tells when a phone could not be disconnected and keeps it', () => {
    http.expectOne(PHONES).flush({ available: true, phoneAppUrl: 'https://a.pl', phones: [PIXEL] });

    phonesService.disconnect(PIXEL);
    confirmService.confirm();
    http
      .expectOne(`${PHONES}/phone-1`)
      .flush(null, { status: 500, statusText: 'Internal Server Error' });

    expect(TestBed.inject(ToastService).current()?.messageKey).toBe('phones.disconnect.failed');
    expect(phonesService.phones()).toEqual([PIXEL]);
  });
});
