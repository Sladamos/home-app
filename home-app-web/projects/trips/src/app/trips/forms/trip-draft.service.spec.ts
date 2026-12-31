import { TestBed } from '@angular/core/testing';
import { Trip } from '../data/trips-models';
import { TripDraftService } from './trip-draft.service';

const TRIP: Trip = {
  id: 'trip-1',
  place: 'Kraków',
  startsOn: '2027-05-01',
  endsOn: '2027-05-03',
  note: '',
  status: 'PLANNED',
  version: 4,
  days: ['2027-05-01', '2027-05-02', '2027-05-03'],
  places: [],
  stays: [],
  costs: [],
  settlement: { totalGrosze: 0, plannedGrosze: 0, paid: [], leadGrosze: 0 },
};

describe('TripDraftService', () => {
  let service: TripDraftService;

  beforeEach(() => {
    service = TestBed.inject(TripDraftService);
  });

  const openedAt = (shown: Trip) => ({ draft: service.draftOf(shown), version: shown.version });

  it('asks for a place and for the first day of a dated trip', () => {
    const errors = service.errorsOf(service.empty(true));

    expect(errors).toEqual({
      place: 'trips.validation.place',
      startsOn: 'trips.validation.startsOn',
    });
  });

  it('lets an idea be saved without any day', () => {
    const draft = { ...service.empty(false), place: 'Lizbona' };

    expect(service.errorsOf(draft)).toEqual({});
    expect(service.putOf(draft)).toEqual({ place: 'Lizbona', note: '' });
  });

  it('refuses an end before the start and a trip longer than a year', () => {
    const draft = { ...service.empty(true), place: 'Rzym', startsOn: '2027-05-03' };

    expect(service.errorsOf({ ...draft, endsOn: '2027-05-02' }).endsOn).toBe(
      'trips.validation.dates',
    );
    expect(service.errorsOf({ ...draft, endsOn: '2028-05-03' }).endsOn).toBe(
      'trips.validation.dates',
    );
    expect(service.errorsOf({ ...draft, endsOn: '2028-05-02' }).endsOn).toBeUndefined();
  });

  it('makes a one day trip when the end is left empty', () => {
    const draft = { ...service.empty(true), place: ' Gdańsk ', startsOn: '2027-06-10' };

    expect(service.putOf(draft)).toEqual({
      place: 'Gdańsk',
      note: '',
      startsOn: '2027-06-10',
      endsOn: '2027-06-10',
    });
  });

  it('sends only what changed, and the dates as a whole', () => {
    const draft = { ...service.draftOf(TRIP), endsOn: '2027-05-04' };

    expect(service.patchOf(draft, openedAt(TRIP))).toEqual({
      version: 4,
      dates: { startsOn: '2027-05-01', endsOn: '2027-05-04' },
    });
  });

  it('clears the dates when a planned trip becomes an idea', () => {
    const draft = { ...service.draftOf(TRIP), dated: false };

    expect(service.patchOf(draft, openedAt(TRIP))).toEqual({ version: 4, dates: {} });
  });

  it('sends nothing but the version when nothing changed', () => {
    expect(service.patchOf(service.draftOf(TRIP), openedAt(TRIP))).toEqual({ version: 4 });
  });
  it('sends only what was typed, against the newest version, when somebody changed the trip meanwhile', () => {
    const opened = { draft: service.draftOf({ ...TRIP, note: '' }), version: 9 };
    const draft = { ...opened.draft, place: 'Kraków i Wieliczka' };

    expect(service.patchOf(draft, opened)).toEqual({ version: 9, place: 'Kraków i Wieliczka' });
  });
});
