import { TestBed } from '@angular/core/testing';
import { Stay } from '../data/trips-models';
import { translationTesting } from '../../../testing/translation-testing';
import { StayDraftService } from './stay-draft.service';

const STAY: Stay = {
  id: 'stay-1',
  name: 'Apartament',
  startsOn: '2027-05-01',
  endsOn: '2027-05-03',
  checkIn: '15:00:00',
  priceGrosze: 84_000,
  booked: true,
  address: 'Długa 1',
  link: '',
  note: '',
  version: 2,
};

describe('StayDraftService', () => {
  let service: StayDraftService;

  beforeEach(() => {
    TestBed.configureTestingModule({ imports: [translationTesting] });
    service = TestBed.inject(StayDraftService);
  });

  const openedAt = (shown: Stay) => ({ draft: service.draftOf(shown), version: shown.version });

  it('starts with the dates of the trip', () => {
    const draft = service.empty({ startsOn: '2027-05-01', endsOn: '2027-05-03' });

    expect(draft.startsOn).toBe('2027-05-01');
    expect(draft.endsOn).toBe('2027-05-03');
  });

  it('asks for a name and a readable price', () => {
    const draft = { ...service.empty({}), price: '12,345' };

    expect(service.errorsOf(draft)).toEqual({
      name: 'trips.validation.name',
      price: 'trips.validation.price',
    });
  });

  it('reads the price in złoty as grosze', () => {
    const draft = { ...service.empty({}), name: 'Hostel', price: '420,50' };

    expect(service.putOf(draft, 'trip-1').priceGrosze).toBe(42_050);
  });

  it('clears the price and the check-in when they are emptied', () => {
    const draft = { ...service.draftOf(STAY), price: '', checkIn: '' };

    expect(service.patchOf(draft, openedAt(STAY))).toEqual({ version: 2, price: {}, checkIn: '' });
  });

  it('sends nothing but the version when nothing changed', () => {
    expect(service.patchOf(service.draftOf(STAY), openedAt(STAY))).toEqual({ version: 2 });
  });
  it('sends only what was typed, against the newest version, when somebody changed the stay meanwhile', () => {
    const opened = { draft: service.draftOf({ ...STAY, priceGrosze: undefined }), version: 6 };
    const draft = { ...opened.draft, note: 'Klucze u sąsiadki' };

    expect(service.patchOf(draft, opened)).toEqual({ version: 6, note: 'Klucze u sąsiadki' });
  });
});
