import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { APP_STORAGE, ToastService } from '@home-app/shell';
import { MemoryStorage } from '@home-app/shell/testing';
import { translationTesting } from '../../../testing/translation-testing';
import { TripsApiService } from './trips-api.service';
import { Trip, TripSummary } from './trips-models';
import { TripsService } from './trips.service';

const SUMMARY: TripSummary = {
  id: 'trip-1',
  place: 'Kraków',
  startsOn: '2027-05-01',
  endsOn: '2027-05-02',
  note: '',
  status: 'PLANNED',
  version: 1,
  places: 0,
  totalGrosze: 0,
};

const TRIP: Trip = {
  ...SUMMARY,
  days: ['2027-05-01', '2027-05-02'],
  places: [],
  stays: [],
  costs: [],
  settlement: { totalGrosze: 0, plannedGrosze: 0, paid: [], leadGrosze: 0 },
};

const OFFLINE = { status: 503, statusText: 'Unavailable' };

describe('TripsService', () => {
  let service: TripsService;
  let backend: HttpTestingController;
  let storage: MemoryStorage;

  function answerEverything(): void {
    backend
      .expectOne('/api/trips/seat')
      .flush({ side: 'GUEST', me: 'homeapp_guest_1', hostName: 'Adam' });
    backend.expectOne('/api/trips/people').flush([]);
    backend.expectOne('/api/trips/trips').flush([SUMMARY]);
    backend.expectOne('/api/trips/trash').flush([]);
  }

  function failEverything(): void {
    backend.expectOne('/api/trips/seat').flush({ messageKey: 'trips.offline' }, OFFLINE);
    backend
      .match(() => true)
      .filter((request) => !request.cancelled)
      .forEach((request) => request.flush({}, OFFLINE));
  }

  function start(): void {
    TestBed.configureTestingModule({
      imports: [translationTesting],
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: APP_STORAGE, useValue: storage },
      ],
    });
    service = TestBed.inject(TripsService);
    backend = TestBed.inject(HttpTestingController);
  }

  beforeEach(() => {
    storage = new MemoryStorage();
  });

  it('loads the trips and tells whose they are', () => {
    start();
    service.load();
    answerEverything();

    expect(service.ready()).toBe(true);
    expect(service.isGuest()).toBe(true);
    expect(service.me()).toBe('homeapp_guest_1');
    expect(service.tripsOf('PLANNED')).toEqual([SUMMARY]);
    expect(service.readOnly()).toBe(false);
  });

  it('shows the trips loaded last, read only, when the database does not answer', () => {
    start();
    service.load();
    answerEverything();
    service.open('trip-1');
    backend.expectOne('/api/trips/trips/trip-1').flush(TRIP);
    TestBed.resetTestingModule();

    start();
    service.load();
    failEverything();

    expect(service.ready()).toBe(true);
    expect(service.readOnly()).toBe(true);
    expect(service.trips()).toEqual([SUMMARY]);
    service.open('trip-1');
    backend.expectOne('/api/trips/trips/trip-1').flush({}, OFFLINE);
    expect(service.current()).toEqual(TRIP);
  });

  it('fails to load when nothing was ever loaded and the database does not answer', () => {
    start();
    service.load();
    failEverything();

    expect(service.loading()).toBe('FAILED');
  });

  it('saves nothing while read only', () => {
    start();
    service.load();
    answerEverything();
    service.load();
    failEverything();
    let saved = false;

    service.save(TestBed.inject(TripsApiService).emptyTrash(), () => (saved = true));

    backend.expectNone('/api/trips/trash');
    expect(saved).toBe(false);
  });

  it('keeps the changed trip that a change answers with and tells about a conflict', () => {
    start();
    service.load();
    answerEverything();
    service.open('trip-1');
    backend.expectOne('/api/trips/trips/trip-1').flush(TRIP);
    const toastService = TestBed.inject(ToastService);

    service.save(
      TestBed.inject(TripsApiService).patchTrip('trip-1', { version: 1, place: 'Gdańsk' }),
      () => undefined,
    );
    backend
      .expectOne({ method: 'PATCH', url: '/api/trips/trips/trip-1' })
      .flush({ ...TRIP, place: 'Gdańsk', version: 2 });
    answerEverything();

    expect(service.current()?.place).toBe('Gdańsk');

    service.save(
      TestBed.inject(TripsApiService).patchTrip('trip-1', { version: 1, place: 'Sopot' }),
      () => undefined,
    );
    backend
      .expectOne({ method: 'PATCH', url: '/api/trips/trips/trip-1' })
      .flush({ messageKey: 'trips.conflict' }, { status: 409, statusText: 'Conflict' });

    expect(toastService.current()?.messageKey).toBe('trips.conflict');
    answerEverything();
    backend.expectOne('/api/trips/trips/trip-1').flush(TRIP);
  });

  it('names the owner of the visited trips by the name from the code', () => {
    start();
    service.load();
    backend
      .expectOne('/api/trips/seat')
      .flush({ side: 'GUEST', me: 'homeapp_guest_1', hostName: 'Adam' });
    backend.expectOne('/api/trips/people').flush([
      { id: 'owner', name: '', owner: true, me: false, active: true },
      { id: 'homeapp_guest_1', name: 'Ola', owner: false, me: true, active: true },
      { id: 'homeapp_guest_2', name: 'Kasia', owner: false, me: false, active: true },
    ]);
    backend.expectOne('/api/trips/trips').flush([]);
    backend.expectOne('/api/trips/trash').flush([]);
    const names = { me: 'Ja', owner: 'Właściciel' };

    expect(service.personName('owner', names)).toBe('Adam');
    expect(service.personName('homeapp_guest_1', names)).toBe('Ja');
    expect(service.personName('homeapp_guest_2', names)).toBe('Kasia');
    expect(service.personName('homeapp_guest_9', names)).toBe('?');
  });
});
