import { TestBed } from '@angular/core/testing';
import { Place, Trip } from '../data/trips-models';
import { PlaceDraftService } from './place-draft.service';

const PLACE: Place = {
  id: 'place-1',
  name: 'Wawel',
  day: '2027-05-01',
  time: '10:00:00',
  note: '',
  link: '',
  sortKey: 2,
  version: 3,
  marks: [],
};

const TRIP: Trip = {
  id: 'trip-1',
  place: 'Kraków',
  startsOn: '2027-05-01',
  endsOn: '2027-05-02',
  note: '',
  status: 'PLANNED',
  version: 1,
  days: ['2027-05-01', '2027-05-02'],
  places: [PLACE, { ...PLACE, id: 'place-2', day: undefined, sortKey: 7 }],
  stays: [],
  costs: [],
  settlement: { totalGrosze: 0, plannedGrosze: 0, paid: [], leadGrosze: 0 },
};

describe('PlaceDraftService', () => {
  let service: PlaceDraftService;

  beforeEach(() => {
    service = TestBed.inject(PlaceDraftService);
  });

  const openedAt = (shown: Place) => ({ draft: service.draftOf(shown), version: shown.version });

  it('asks for a name', () => {
    expect(service.errorsOf(service.empty()).name).toBe('trips.validation.name');
  });

  it('reads 9:30 and 9.30 as a time but not 25:00', () => {
    const draft = { ...service.empty(), name: 'Rynek' };

    expect(service.timeOf({ ...draft, time: '9:30' })).toBe('09:30');
    expect(service.timeOf({ ...draft, time: '9.30' })).toBe('09:30');
    expect(service.errorsOf({ ...draft, time: '25:00' }).time).toBe('trips.validation.time');
  });

  it('accepts only web links', () => {
    const draft = { ...service.empty(), name: 'Rynek' };

    expect(service.errorsOf({ ...draft, link: 'javascript:alert(1)' }).link).toBe(
      'trips.validation.link',
    );
    expect(service.errorsOf({ ...draft, link: 'https://maps.example/x' }).link).toBeUndefined();
  });

  it('puts a new place at the end of its day', () => {
    const draft = { ...service.empty(), name: 'Kazimierz', day: '2027-05-01' };

    expect(service.putOf(draft, TRIP).sortKey).toBe(3);
    expect(service.putOf({ ...draft, day: '' }, TRIP).sortKey).toBe(8);
    expect(service.putOf({ ...draft, day: '2027-05-02' }, TRIP).sortKey).toBe(1);
  });

  it('clears the time with an empty text', () => {
    const draft = { ...service.draftOf(PLACE), time: '' };

    expect(service.patchOf(draft, openedAt(PLACE))).toEqual({ version: 3, time: '' });
  });

  it('sends nothing but the version when nothing changed', () => {
    expect(service.patchOf(service.draftOf(PLACE), openedAt(PLACE))).toEqual({ version: 3 });
  });
  it('sends only what was typed, against the newest version, when somebody changed the place meanwhile', () => {
    const opened = { draft: service.draftOf({ ...PLACE, time: undefined }), version: 7 };
    const draft = { ...opened.draft, name: 'Wawel i katedra' };

    expect(service.patchOf(draft, opened)).toEqual({ version: 7, name: 'Wawel i katedra' });
  });
});
